import { Component } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { AuthResponse, DefinirSenhaPayload } from '../../core/models/user.model';

type Modo = 'redefinir' | 'convite';

const TEXTOS: Record<Modo, { titulo: string; subtitulo: string; botao: string }> = {
  redefinir: {
    titulo: 'Redefinir senha',
    subtitulo: 'Escolha uma nova senha para acessar sua conta.',
    botao: 'Salvar nova senha',
  },
  convite: {
    titulo: 'Ative sua conta',
    subtitulo: 'Crie uma senha para acompanhar seus projetos e avaliar os vídeos.',
    botao: 'Criar conta',
  },
};

function senhasIguais(group: AbstractControl): ValidationErrors | null {
  const senha = group.get('senha')?.value;
  const confirmacao = group.get('confirmacao')?.value;
  return senha && confirmacao && senha !== confirmacao ? { senhasDiferentes: true } : null;
}

@Component({
  selector: 'app-definir-senha',
  templateUrl: './definir-senha.component.html',
  styleUrls: ['../login-form/login-form.component.scss', '../esqueci-senha/esqueci-senha.component.scss'],
  standalone: false,
})
export class DefinirSenhaComponent {
  readonly modo: Modo;
  readonly token: string;
  readonly textos: { titulo: string; subtitulo: string; botao: string };
  form: FormGroup;
  loading = false;
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router,
    route: ActivatedRoute,
  ) {
    this.modo = route.snapshot.data['modo'] === 'convite' ? 'convite' : 'redefinir';
    this.token = route.snapshot.queryParamMap.get('token') ?? '';
    this.textos = TEXTOS[this.modo];
    this.form = this.fb.group({
      senha: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(12)]],
      confirmacao: ['', Validators.required],
    }, { validators: senhasIguais });
  }

  get erroConfirmacao(): string {
    const confirmacao = this.form.get('confirmacao');
    return this.form.hasError('senhasDiferentes') && confirmacao?.touched ? 'As senhas não conferem.' : '';
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload: DefinirSenhaPayload = { token: this.token, senha: this.form.value.senha };
    const requisicao: Observable<AuthResponse> = this.modo === 'convite'
      ? this.authService.ativarConta(payload)
      : this.authService.redefinirSenha(payload);

    this.errorMessage = '';
    this.loading = true;
    requisicao.subscribe({
      next: (res) => {
        this.loading = false;
        this.router.navigate([res.user.tipo === 'cliente' ? '/portal' : '/dashboard']);
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.errorMessage = err.error?.fieldErrors?.senha
          ?? err.error?.message
          ?? 'Não foi possível salvar a senha. Tente novamente.';
      }
    });
  }
}
