import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { LoginRequest } from './loginRequest';
import { RegisterRequest } from './registerRequest';
import { AuthResponse } from './authResponse';
import { VerifyCodeRequest } from './verifyCodeRequest';
import { ForgotPasswordRequest } from './forgotPasswordRequest';
import { ResetPasswordRequest } from './resetPasswordRequest';
import  {  Observable, throwError, BehaviorSubject, tap, map, catchError} from 'rxjs';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class LoginService {

  currentUserLoginOn: BehaviorSubject<boolean> = new BehaviorSubject<boolean>(false);
  currentUserData: BehaviorSubject<String> =new BehaviorSubject<String>("");
  currentUserRole: BehaviorSubject<string> = new BehaviorSubject<string>("");

  constructor(private http: HttpClient) { 
    this.currentUserLoginOn=new BehaviorSubject<boolean>(sessionStorage.getItem("token")!=null);
    this.currentUserData=new BehaviorSubject<String>(sessionStorage.getItem("token") || "");
    this.currentUserRole=new BehaviorSubject<string>(sessionStorage.getItem("role") || "");
  }

  login(credentials:LoginRequest):Observable<AuthResponse>{
    return this.http.post<AuthResponse>(environment.urlHost+"auth/login",credentials).pipe(
      catchError(this.handleError)
    );
  }

  verifyCode(credentials:VerifyCodeRequest):Observable<string>{
    return this.http.post<AuthResponse>(environment.urlHost+"auth/verify-code",credentials).pipe(
      tap((userData) => {
        if (userData.token) {
          sessionStorage.setItem("token", userData.token);
          const role = this.getRoleFromToken(userData.token);
          sessionStorage.setItem("role", role);
          this.currentUserData.next(userData.token);
          this.currentUserRole.next(role);
          this.currentUserLoginOn.next(true);
        }
      }),
      map((userData)=> userData.token || ""),
      catchError(this.handleError)
    );
  }

  forgotPassword(credentials:ForgotPasswordRequest):Observable<AuthResponse>{
    return this.http.post<AuthResponse>(environment.urlHost+"auth/forgot-password",credentials).pipe(
      catchError(this.handleError)
    );
  }

  resetPassword(credentials:ResetPasswordRequest):Observable<AuthResponse>{
    return this.http.post<AuthResponse>(environment.urlHost+"auth/reset-password",credentials).pipe(
      catchError(this.handleError)
    );
  }

  register(credentials:RegisterRequest):Observable<AuthResponse>{
    return this.http.post<AuthResponse>(environment.urlHost+"auth/register",credentials).pipe(
      catchError(this.handleError)
    );
  }

  logout():void{
    sessionStorage.removeItem("token");
    sessionStorage.removeItem("role");
    this.currentUserData.next("");
    this.currentUserRole.next("");
    this.currentUserLoginOn.next(false);
  }

  get userData():Observable<String>{
    return this.currentUserData.asObservable();
  }

  get userLoginOn(): Observable<boolean>{
    return this.currentUserLoginOn.asObservable();
  }

  get userRole(): Observable<string>{
    return this.currentUserRole.asObservable();
  }

  get userToken():String{
    return this.currentUserData.value;
  }

  get role(): string{
    return this.currentUserRole.value || sessionStorage.getItem("role") || "";
  }

  get username(): string{
    return this.getUsernameFromToken(this.currentUserData.value.toString() || sessionStorage.getItem("token") || "");
  }

  getHomeRouteByRole(role: string = this.role): string {
    if (role === "ADMIN") {
      return "/admin";
    }

    if (role === "EMPLEADO") {
      return "/empleado";
    }

    if (role === "REPARTIDOR") {
      return "/repartidor";
    }

    return "/inicio";
  }

  private getRoleFromToken(token:string): string{
    try {
      const payload = token.split(".")[1];
      const decodedPayload = atob(payload.replace(/-/g, "+").replace(/_/g, "/"));
      return JSON.parse(decodedPayload).role || "USER";
    } catch {
      return "USER";
    }
  }

  private getUsernameFromToken(token:string): string{
    try {
      const payload = token.split(".")[1];
      const decodedPayload = atob(payload.replace(/-/g, "+").replace(/_/g, "/"));
      return JSON.parse(decodedPayload).sub || "";
    } catch {
      return "";
    }
  }

  private handleError(error:HttpErrorResponse){
    if(error.status===0){
      return throwError(()=> new Error('No se pudo conectar con el servidor local. Verifica que Spring Boot este ejecutandose en http://localhost:8080.'));
    }

    const message = typeof error.error === 'string'
      ? error.error
      : error.error?.message || '';

    if (message) {
      if (message.toLowerCase() === 'bad credentials') {
        return throwError(()=> new Error('Credenciales incorrectas. Verifica tu DNI/correo y contraseña.'));
      }
      return throwError(()=> new Error(message));
    }

    if(error.status===409){
      return throwError(()=> new Error('Ya existe una cuenta registrada con ese documento o correo.'));
    }

    if(error.status===401 || error.status===403){
      return throwError(()=> new Error('Credenciales incorrectas. Verifica tu DNI/correo y contraseña.'));
    }

    return throwError(()=> new Error('Algo fallo. Por favor intente nuevamente.'));
  }

}


