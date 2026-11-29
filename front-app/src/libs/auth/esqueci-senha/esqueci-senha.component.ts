import { Component } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-esqueci-senha',
  templateUrl: './esqueci-senha.component.html',
  styleUrls: ['../login-form/login-form.component.scss', './esqueci-senha.component.scss'],
  standalone: false,
})
export class EsqueciSenhaComponent {
  form: FormGroup;
  loading = false;
  enviado = false;
  errorMessage = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
  ) {
    this.form = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
    });
  }

  get email(): string {
    return this.form.value.email?.trim() ?? '';
  }

  enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.errorMessage = '';
    this.loading = true;
    this.authService.esqueciSenha(this.email).subscribe({
      next: () => {
        this.loading = false;
        this.enviado = true;
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.errorMessage = err.error?.message ?? 'Não foi possível enviar o e-mail. Tente novamente.';
      }
    });
  }

  tentarNovamente(): void {
    this.enviado = false;
  }
}
