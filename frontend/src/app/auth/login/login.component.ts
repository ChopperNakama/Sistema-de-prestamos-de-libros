import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators} from '@angular/forms';
import { Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { LoginRequest } from '../../services/auth/loginRequest';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {
  loginError:string="";
  loginInfo:string="";
  recoveryError:string="";
  recoveryInfo:string="";
  showPassword = false;
  showNewPassword = false;
  loading = false;
  twoFactorPending = false;
  recoveryMode = false;
  recoveryCodeSent = false;
  recoveryType: 'dni' | 'email' = 'dni';
  pendingUsername = "";
  recoveryUsername = "";
  loginForm=this.formBuilder.group({
    username:['',Validators.required],
    password: ['',Validators.required],
  })
  codeForm=this.formBuilder.group({
    code:['',[Validators.required, Validators.pattern(/^[0-9]{6}$/)]],
  })
  recoveryForm=this.formBuilder.group({
    dni:['',[Validators.pattern(/^[0-9]{8}$/)]],
    email:['',[Validators.email]],
  })
  resetPasswordForm=this.formBuilder.group({
    code:['',[Validators.required, Validators.pattern(/^[0-9]{6}$/)]],
    password: ['',[Validators.required, Validators.minLength(8)]],
    confirmPassword: ['',[Validators.required]],
  })
  constructor(private formBuilder:FormBuilder, private router:Router, private loginService: LoginService) { }

  ngOnInit(): void {
  }

  get email(){
    return this.loginForm.controls.username;
  }

  get password()
  {
    return this.loginForm.controls.password;
  }

  normalizeLoginIdentifier(): void {
    const control = this.loginForm.controls.username;
    const value = control.value || "";
    if (/^[0-9]+$/.test(value)) {
      control.setValue(value.slice(0, 8), { emitEvent: false });
    }
  }

  login(){
    if(this.loginForm.valid){
      this.loginError="";
      this.loginInfo="";
      this.loading = true;
      const request = {
        username: this.loginForm.controls.username.value || "",
        password: this.loginForm.controls.password.value || ""
      };
      this.loginService.login(request as LoginRequest).subscribe({
        next: (authData) => {
          this.loading = false;
          this.pendingUsername = this.loginForm.controls.username.value || "";
          this.twoFactorPending = authData.requiresTwoFactor;
          this.loginInfo = authData.message || "Ingresa el código enviado a tu correo.";
        },
        error: (errorData) => {
          this.loading = false;
          this.loginError=errorData.message;
        },
      })

    }
    else{
      this.loginForm.markAllAsTouched();
      this.loginError="Ingresa tu DNI o correo y contraseña.";
    }
  }

  verifyCode(){
    if(this.codeForm.valid && this.pendingUsername){
      this.loginError="";
      this.loading = true;
      this.loginService.verifyCode({
        username: this.pendingUsername,
        code: this.codeForm.controls.code.value || ""
      }).subscribe({
        next: () => {},
        error: (errorData) => {
          this.loading = false;
          this.loginError=errorData.message;
        },
        complete: () => {
          this.loading = false;
          this.router.navigateByUrl(this.loginService.getHomeRouteByRole());
          this.loginForm.reset();
          this.codeForm.reset();
          this.twoFactorPending = false;
          this.pendingUsername = "";
        }
      })
    }
    else{
      this.codeForm.markAllAsTouched();
      this.loginError="Ingresa el código de 6 dígitos enviado a tu correo.";
    }
  }

  cancelTwoFactor(){
    this.twoFactorPending = false;
    this.pendingUsername = "";
    this.loginInfo = "";
    this.loginError = "";
    this.codeForm.reset();
  }

  showRecovery(){
    this.recoveryMode = true;
    this.twoFactorPending = false;
    this.loginError = "";
    this.loginInfo = "";
    this.recoveryError = "";
    this.recoveryInfo = "";
  }

  backToLogin(){
    this.recoveryMode = false;
    this.recoveryCodeSent = false;
    this.recoveryUsername = "";
    this.recoveryError = "";
    this.recoveryInfo = "";
    this.loading = false;
    this.recoveryForm.reset();
    this.resetPasswordForm.reset();
  }

  setRecoveryType(type: 'dni' | 'email'){
    this.recoveryType = type;
    this.recoveryError = "";
    this.recoveryInfo = "";
    this.recoveryForm.reset();
  }

  onlyRecoveryDni(): void {
    const control = this.recoveryForm.controls.dni;
    control.setValue((control.value || '').replace(/[^0-9]/g, '').slice(0, 8), { emitEvent: false });
  }

  requestPasswordReset(){
    const identifier = this.recoveryType === 'dni'
      ? (this.recoveryForm.controls.dni.value || "").replace(/[^0-9]/g, '').slice(0, 8)
      : this.recoveryForm.controls.email.value || "";

    if(!identifier || (this.recoveryType === 'dni' && this.recoveryForm.controls.dni.invalid)
      || (this.recoveryType === 'email' && this.recoveryForm.controls.email.invalid)){
      this.recoveryForm.markAllAsTouched();
      this.recoveryError = this.recoveryType === 'dni'
        ? "Ingresa un DNI válido de 8 dígitos."
        : "Ingresa un correo válido.";
      return;
    }

    this.recoveryError = "";
    this.recoveryInfo = "";
    this.loading = true;
    this.loginService.forgotPassword({
      recoveryType: this.recoveryType === 'dni' ? 'dni' : 'email',
      identifier
    }).subscribe({
      next: (response) => {
        this.loading = false;
        this.recoveryCodeSent = true;
        this.recoveryUsername = identifier;
        this.recoveryInfo = response.message || "Te enviamos un código para restablecer tu contraseña.";
      },
      error: (errorData) => {
        this.loading = false;
        this.recoveryError = errorData.message;
      }
    })
  }

  updatePassword(){
    const password = this.resetPasswordForm.controls.password.value || "";
    const confirmPassword = this.resetPasswordForm.controls.confirmPassword.value || "";

    if(this.resetPasswordForm.invalid){
      this.resetPasswordForm.markAllAsTouched();
      this.recoveryError = "Ingresa el código y una contraseña de al menos 8 caracteres.";
      return;
    }

    if(password !== confirmPassword){
      this.recoveryError = "Las contraseñas no coinciden.";
      return;
    }

    if(!this.recoveryUsername){
      this.recoveryError = "Solicita un nuevo código de recuperación.";
      return;
    }

    this.recoveryError = "";
    this.loading = true;
    this.loginService.resetPassword({
      username: this.recoveryUsername,
      code: this.resetPasswordForm.controls.code.value || "",
      password
    }).subscribe({
      next: (response) => {
        this.loading = false;
        this.recoveryInfo = response.message || "Contraseña actualizada correctamente.";
        this.recoveryCodeSent = false;
        this.recoveryForm.reset();
        this.resetPasswordForm.reset();
      },
      error: (errorData) => {
        this.loading = false;
        this.recoveryError = errorData.message;
      }
    })
  }

  goToRegister(){
    this.router.navigateByUrl('/crear-cuenta');
  }

}


