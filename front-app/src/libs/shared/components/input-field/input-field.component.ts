import {
  Component, Input, OnInit, Optional, Self
} from '@angular/core';
import {
  ControlValueAccessor, NgControl, ValidationErrors
} from '@angular/forms';

export type InputType = 'text' | 'email' | 'tel' | 'password' | 'textarea' | 'date';

let proximoId = 0;

@Component({
  selector: 'app-input-field',
  standalone: false,
  templateUrl: './input-field.component.html',
  styleUrls: ['./input-field.component.scss'],
})
export class InputFieldComponent implements ControlValueAccessor, OnInit {

  @Input() label = '';
  @Input() placeholder = '';
  @Input() type: InputType = 'text';
  @Input() prefixIcon = '';
  @Input() hint = '';
  @Input() maxLength?: number;
  @Input() minLength?: number;
  @Input() pattern?: string;
  @Input() rows = 3;
  @Input() error = '';

  @Input() errorRequired = 'Este campo é obrigatório.';
  @Input() errorEmail = 'Informe um e-mail válido.';
  @Input() errorMin = '';
  @Input() errorMax = '';
  @Input() errorPattern = 'Formato inválido.';

  readonly inputId = `app-input-${proximoId++}`;
  showPassword = false;
  value = '';
  dateValue: Date | null = null;
  disabled = false;

  private onChange: (v: string) => void = () => { };
  private onTouched: () => void = () => { };

  constructor(@Optional() @Self() private ngControl?: NgControl) {
    if (this.ngControl) {
      this.ngControl.valueAccessor = this;
    }
  }

  ngOnInit(): void {
    if (!this.errorMin && this.minLength) {
      this.errorMin = `Mínimo de ${this.minLength} caracteres.`;
    }
    if (!this.errorMax && this.maxLength) {
      this.errorMax = `Máximo de ${this.maxLength} caracteres.`;
    }
  }

  get errors(): ValidationErrors | null {
    const control = this.ngControl?.control;
    const result = (!control || !(control.touched || control.dirty)) ? null : control.errors;
    return result;
  }

  get hasError(): boolean {
    return !!this.errors || !!this.error;
  }

  get currentLength(): number {
    return this.value?.length ?? 0;
  }

  //controla o visualizador da senha
  get resolvedType(): string {
    if (this.type === 'password') return this.showPassword ? 'text' : 'password';
    return this.type;
  }

  onDateChange(date: Date | null): void {
    const pad = (n: number) => String(n).padStart(2, '0');
    const val = date ? `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` : '';
    this.value = val;
    this.dateValue = date;
    this.onChange(val);
  }

  private parseDate(val: string): Date | null {
    const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(val);
    return match ? new Date(+match[1], +match[2] - 1, +match[3]) : null;
  }

  onInput(event: Event): void {
    const val = (event.target as HTMLInputElement).value;
    this.value = val;
    this.onChange(val);
  }

  onBlur(): void {
    this.onTouched();
  }

  writeValue(val: string): void {
    this.value = val ?? '';
    this.dateValue = this.parseDate(this.value);
  }

  registerOnChange(fn: any): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: any): void {
    this.onTouched = fn;
  }

  setDisabledState(d: boolean): void {
    this.disabled = d;
  }
}
