import { Inject, Injectable, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { EMPTY, Observable } from 'rxjs';
import { tap } from 'rxjs/operators';
import { API_URL } from '../api.config';
import {
  LoginPayload,
  RegisterPayload,
  AuthResponse,
  DefinirSenhaPayload,
  User,
  UserRole,
  UpdateUserPayload,
} from '../models/user.model';

@Injectable({ providedIn: 'root' })
export class AuthService {

  private readonly API = `${API_URL}/auth`;
  private readonly TOKEN_KEY = 'takehub_token';
  private readonly isBrowser: boolean;

  constructor(
    private readonly http: HttpClient,
    @Inject(PLATFORM_ID) platformId: object,
  ) {
    this.isBrowser = isPlatformBrowser(platformId);
  }

  login(payload: LoginPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API}/login`, payload).pipe(
      tap(res => this.saveToken(res.token, !!payload.lembrarMe))
    );
  }

  register(payload: RegisterPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API}/register`, payload).pipe(
      tap(res => this.saveToken(res.token))
    );
  }

  esqueciSenha(email: string): Observable<void> {
    return this.http.post<void>(`${this.API}/esqueci-senha`, { email });
  }

  redefinirSenha(payload: DefinirSenhaPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API}/redefinir-senha`, payload).pipe(
      tap(res => this.saveToken(res.token))
    );
  }

  ativarConta(payload: DefinirSenhaPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.API}/ativar-conta`, payload).pipe(
      tap(res => this.saveToken(res.token))
    );
  }

  logout(): void {
    if (this.isBrowser) {
      localStorage.removeItem(this.TOKEN_KEY);
      sessionStorage.removeItem(this.TOKEN_KEY);
    }
  }

  getCurrentUser(): Observable<User> {
    if (!this.isBrowser) {
      return EMPTY;
    }
    return this.http.get<User>(`${this.API}/me`);
  }

  updateCurrentUser(dados: UpdateUserPayload): Observable<User> {
    return this.http.put<User>(`${this.API}/me`, dados);
  }

  isAuthenticated(): boolean {
    return !!this.getToken();
  }

  getUserRole(): UserRole | null {
    const token = this.getToken();
    if (!token) return null;

    const tipo = this.decodePayload(token)?.['tipo'];
    return typeof tipo === 'string' ? (tipo.toLowerCase() as UserRole) : null;
  }

  getHomeRoute(): string {
    return this.getUserRole() === 'cliente' ? '/portal' : '/dashboard';
  }

  getToken(): string | null {
    if (!this.isBrowser) return null;

    const token = sessionStorage.getItem(this.TOKEN_KEY) ?? localStorage.getItem(this.TOKEN_KEY);
    if (token && this.isExpired(token)) {
      this.logout();
      return null;
    }
    return token;
  }

  private saveToken(token: string, lembrarMe = false): void {
    if (!this.isBrowser) return;

    this.logout();
    const storage = lembrarMe ? localStorage : sessionStorage;
    storage.setItem(this.TOKEN_KEY, token);
  }

  private isExpired(token: string): boolean {
    const exp = this.decodePayload(token)?.['exp'];
    return typeof exp !== 'number' || exp * 1000 <= Date.now();
  }

  private decodePayload(token: string): Record<string, unknown> | null {
    try {
      const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      return JSON.parse(atob(payload));
    } catch {
      return null;
    }
  }
}
