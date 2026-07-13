import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { Usuario } from '../auth/usuario';
import { environment } from '../../../environments/environment';
import { NotificationItem } from '../loan/loan';

@Injectable({
  providedIn: 'root'
})
export class UsuarioService {

  constructor(private http:HttpClient) { }

  getUsuario(numeroDocumento:string):Observable<Usuario>{
    return this.http.get<Usuario>(environment.urlApi+"usuario/"+numeroDocumento).pipe(
      catchError(this.handleError)
    )
  }

  getMiCuenta():Observable<Usuario>{
    return this.http.get<Usuario>(environment.urlApi+"usuario/me").pipe(
      catchError(this.handleError)
    )
  }

  actualizarUsuario(userRequest:Usuario):Observable<any>
  {
    return this.http.put(environment.urlApi+"usuario", userRequest).pipe(
      catchError(this.handleError)
    )
  }

  actualizarMiCuenta(userRequest:Usuario):Observable<Usuario>
  {
    return this.http.put<Usuario>(environment.urlApi+"usuario/me", userRequest).pipe(
      catchError(this.handleError)
    )
  }

  cambiarContrasena(currentPassword:string, newPassword:string):Observable<any>
  {
    return this.http.put(environment.urlApi+"usuario/me/password", { currentPassword, newPassword }).pipe(
      catchError(this.handleError)
    )
  }

  listarMisNotificaciones(): Observable<NotificationItem[]> {
    return this.http.get<NotificationItem[]>(environment.urlApi+"usuario/me/notificaciones").pipe(
      catchError(this.handleError)
    )
  }

  private handleError(error:HttpErrorResponse){
    if(error.status===0){
      return throwError(()=> new Error('No se pudo conectar con el servidor local.'));
    }

    const message = typeof error.error === 'string'
      ? error.error
      : error.error?.message || 'Algo fallo. Por favor intente nuevamente.';
    return throwError(()=> new Error(message));
  }
}
