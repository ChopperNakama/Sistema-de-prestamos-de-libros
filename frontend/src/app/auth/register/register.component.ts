import { Component } from '@angular/core';
import { AbstractControl, FormBuilder, ValidationErrors, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { RegisterRequest } from '../../services/auth/registerRequest';

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent {
  currentStep = 1;
  loading = false;
  registerError = '';
  successMessage = '';
  showPassword = false;
  showConfirmPassword = false;

  registerForm = this.formBuilder.group({
    documentType: ['dni', Validators.required],
    username: ['', [Validators.required, Validators.pattern(/^[0-9]{8}$/)]],
    firstname: ['', Validators.required],
    lastname: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    confirmEmail: ['', [Validators.required, Validators.email]],
    phone: ['', Validators.pattern(/^[0-9]{0,9}$/)],
    password: ['', [Validators.required, Validators.minLength(8), Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/)]],
    confirmPassword: ['', Validators.required],
  }, {
    validators: [this.sameEmailValidator, this.samePasswordValidator]
  });

  constructor(
    private formBuilder: FormBuilder,
    private router: Router,
    private loginService: LoginService
  ) {}

  get progressWidth(): string {
    return `${[33, 66, 100][this.currentStep - 1]}%`;
  }

  get passwordScore(): number {
    const value = this.registerForm.controls.password.value || '';
    let score = 0;
    if (value.length >= 8) score++;
    if (/[A-Z]/.test(value) && /[a-z]/.test(value)) score++;
    if (/\d/.test(value)) score++;
    if (/[^A-Za-z0-9]/.test(value)) score++;
    return score;
  }

  get passwordLabel(): string {
    if (!this.registerForm.controls.password.value) return 'Ingresa tu contraseña';
    if (this.passwordScore <= 2) return 'Seguridad baja';
    if (this.passwordScore === 3) return 'Seguridad media';
    return 'Seguridad alta';
  }

  get documentLabel(): string {
    return 'Numero de DNI';
  }

  get documentPlaceholder(): string {
    return 'Ej: 12345678';
  }

  get documentMaxLength(): number {
    return 8;
  }

  nextStep(): void {
    if (!this.validateStep(this.currentStep)) return;
    this.currentStep = Math.min(this.currentStep + 1, 3);
  }

  previousStep(): void {
    this.currentStep = Math.max(this.currentStep - 1, 1);
    this.registerError = '';
  }

  updateDocumentRules(): void {
    const username = this.registerForm.controls.username;
    username.reset('');
    username.setValidators([Validators.required, Validators.pattern(/^[0-9]{8}$/)]);
    username.updateValueAndValidity();
  }

  onlyNumbers(controlName: 'username' | 'phone'): void {
    const control = this.registerForm.controls[controlName];
    control.setValue((control.value || '').replace(/[^0-9]/g, ''), { emitEvent: false });
  }

  register(): void {
    this.registerError = '';
    this.successMessage = '';

    const invalidStep = this.getFirstInvalidStep();

    if (invalidStep) {
      this.registerForm.markAllAsTouched();
      this.currentStep = invalidStep;
      this.registerError = this.getStepErrorMessage(invalidStep);
      return;
    }

    const value = this.registerForm.value;
    const request: RegisterRequest = {
      username: (value.username || '').trim(),
      password: value.password || '',
      firstname: (value.firstname || '').trim(),
      lastname: (value.lastname || '').trim(),
      documentType: value.documentType || 'dni',
      email: (value.email || '').trim(),
      phone: (value.phone || '').trim()
    };

    this.loading = true;
    this.loginService.register(request).subscribe({
      next: (response) => {
        this.successMessage = response.message || 'Te enviamos un enlace de verificación a tu correo. Revisa tu bandeja de entrada.';
        this.registerForm.reset({ documentType: 'dni' });
        this.currentStep = 1;
      },
      error: (errorData) => {
        this.registerError = errorData.message;
        this.loading = false;
      },
      complete: () => {
        this.loading = false;
      }
    });
  }

  goToLogin(): void {
    this.router.navigateByUrl('/iniciar-sesion');
  }

  private validateStep(step: number): boolean {
    const controlsByStep = [
      ['username', 'firstname', 'lastname'],
      ['email', 'confirmEmail', 'phone'],
      ['password', 'confirmPassword']
    ];

    controlsByStep[step - 1].forEach(controlName => {
      this.registerForm.get(controlName)?.markAsTouched();
    });

    if (step === 2 && this.registerForm.hasError('emailsMismatch')) return false;
    if (step === 3 && this.registerForm.hasError('passwordsMismatch')) return false;

    return controlsByStep[step - 1].every(controlName => this.registerForm.get(controlName)?.valid);
  }

  private getFirstInvalidStep(): number | null {
    for (const step of [1, 2, 3]) {
      if (!this.validateStep(step)) {
        return step;
      }
    }

    return null;
  }

  private getStepErrorMessage(step: number): string {
    if (step === 1) {
      return 'Revisa tus datos de identidad. El DNI debe tener 8 dígitos.';
    }

    if (step === 2) {
      if (this.registerForm.hasError('emailsMismatch')) {
        return 'Los correos no coinciden.';
      }

      return 'Revisa tu correo y teléfono. El teléfono debe tener solo números.';
    }

    if (this.registerForm.hasError('passwordsMismatch')) {
      return 'Las contraseñas no coinciden.';
    }

    if (this.registerForm.controls.password.invalid) {
      return 'La contraseña debe tener mínimo 8 caracteres, letras y números.';
    }

    return 'Revisa el formulario e intenta de nuevo.';
  }

  private sameEmailValidator(control: AbstractControl): ValidationErrors | null {
    const email = control.get('email')?.value;
    const confirmEmail = control.get('confirmEmail')?.value;
    return email && confirmEmail && email !== confirmEmail ? { emailsMismatch: true } : null;
  }

  private samePasswordValidator(control: AbstractControl): ValidationErrors | null {
    const password = control.get('password')?.value;
    const confirmPassword = control.get('confirmPassword')?.value;
    return password && confirmPassword && password !== confirmPassword ? { passwordsMismatch: true } : null;
  }
}



