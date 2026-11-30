package com.takehub.backend.auth;

import com.takehub.backend.auth.dto.AuthResponse;
import com.takehub.backend.auth.dto.DefinirSenhaRequest;
import com.takehub.backend.auth.dto.EsqueciSenhaRequest;
import com.takehub.backend.auth.dto.LoginRequest;
import com.takehub.backend.auth.dto.RegisterRequest;
import com.takehub.backend.auth.dto.UpdateUserRequest;
import com.takehub.backend.auth.dto.UserResponse;
import com.takehub.backend.common.exception.ApiException;
import com.takehub.backend.email.NotificacaoService;
import com.takehub.backend.security.JwtService;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Duration INTERVALO_ENTRE_ENVIOS = Duration.ofMinutes(1);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenAcessoService tokenService;
    private final NotificacaoService notificacaoService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenAcessoService tokenService,
            NotificacaoService notificacaoService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenService = tokenService;
        this.notificacaoService = notificacaoService;
    }

    public AuthResponse register(RegisterRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .map(existente -> ativarClientePendente(existente, request))
                .orElseGet(() -> {
                    User novo = new User();
                    novo.setEmail(request.email());
                    novo.setTipo(request.tipo());
                    return novo;
                });

        user.setNome(request.nome());
        user.setSenhaHash(passwordEncoder.encode(request.senha()));
        userRepository.save(user);

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new BadCredentialsException("E-mail ou senha invalidos"));

        if (user.isCadastroPendente() || !passwordEncoder.matches(request.senha(), user.getSenhaHash())) {
            throw new BadCredentialsException("E-mail ou senha invalidos");
        }

        return buildAuthResponse(user, Boolean.TRUE.equals(request.lembrarMe()));
    }

    @Transactional
    public void esqueciSenha(EsqueciSenhaRequest request) {
        userRepository.findByEmailIgnoreCase(request.email().trim()).ifPresent(usuario -> {
            TokenTipo tipo = usuario.isCadastroPendente() ? TokenTipo.CONVITE : TokenTipo.REDEFINICAO_SENHA;
            if (tokenService.emitidoRecentemente(usuario, tipo, INTERVALO_ENTRE_ENVIOS)) {
                return;
            }
            if (tipo == TokenTipo.CONVITE) {
                notificacaoService.conviteCliente(usuario, null);
            } else {
                notificacaoService.redefinicaoSenha(usuario);
            }
        });
    }

    @Transactional
    public AuthResponse redefinirSenha(DefinirSenhaRequest request) {
        User usuario = tokenService.consumir(request.token(), TokenTipo.REDEFINICAO_SENHA);
        return definirSenha(usuario, request.senha());
    }

    @Transactional
    public AuthResponse ativarConta(DefinirSenhaRequest request) {
        User usuario = tokenService.consumir(request.token(), TokenTipo.CONVITE);
        if (!usuario.isCadastroPendente()) {
            throw new ApiException(HttpStatus.CONFLICT, "Esta conta já foi ativada. Entre com seu e-mail e senha.");
        }
        return definirSenha(usuario, request.senha());
    }

    public UserResponse getCurrentUser(User user) {
        return UserResponse.from(user);
    }

    public UserResponse updateCurrentUser(User user, UpdateUserRequest request) {
        if (!user.getEmail().equalsIgnoreCase(request.email()) && userRepository.existsByEmail(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "E-mail ja cadastrado");
        }

        user.setNome(request.nome());
        user.setEmail(request.email());
        user.setTelefone(request.telefone());
        user.setCargo(request.cargo());
        userRepository.save(user);

        return UserResponse.from(user);
    }

    /**
     * Cliente cadastrado por um editor (ainda sem senha) assume a conta ao se registrar
     * com o mesmo e-mail, herdando os projetos ja vinculados a ele.
     */
    private User ativarClientePendente(User existente, RegisterRequest request) {
        if (!existente.isCadastroPendente() || request.tipo() != UserRole.CLIENTE) {
            throw new ApiException(HttpStatus.CONFLICT, "E-mail ja cadastrado");
        }
        return existente;
    }

    private AuthResponse definirSenha(User usuario, String senha) {
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        userRepository.save(usuario);
        return buildAuthResponse(usuario);
    }

    private AuthResponse buildAuthResponse(User user) {
        return buildAuthResponse(user, false);
    }

    private AuthResponse buildAuthResponse(User user, boolean lembrarMe) {
        String token = jwtService.generateToken(user, lembrarMe);
        return new AuthResponse(token, UserResponse.from(user));
    }
}
