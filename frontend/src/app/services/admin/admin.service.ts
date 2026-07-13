import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminAnalytics, AdminStats, Empleado, Repartidor } from './admin';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private readonly baseUrl = environment.urlApi + 'admin';

  constructor(private http: HttpClient) { }

  getStats(): Observable<AdminStats> {
    return this.http.get<AdminStats>(`${this.baseUrl}/stats`).pipe(
      catchError(this.handleError)
    );
  }

  getAnalytics(inicio?: string, fin?: string): Observable<AdminAnalytics> {
    let params = new HttpParams();
    if (inicio) {
      params = params.set('inicio', inicio);
    }
    if (fin) {
      params = params.set('fin', fin);
    }

    return this.http.get<AdminAnalytics>(`${this.baseUrl}/analytics`, { params }).pipe(
      catchError(this.handleError)
    );
  }

  listarEmpleados(): Observable<Empleado[]> {
    return this.http.get<Empleado[]>(`${this.baseUrl}/empleados`).pipe(
      catchError(this.handleError)
    );
  }

  crearEmpleado(employee: Empleado): Observable<Empleado> {
    return this.http.post<Empleado>(`${this.baseUrl}/empleados`, employee).pipe(
      catchError(this.handleError)
    );
  }

  actualizarEmpleado(numeroDocumento: string, employee: Empleado): Observable<Empleado> {
    return this.http.put<Empleado>(`${this.baseUrl}/empleados/${numeroDocumento}`, employee).pipe(
      catchError(this.handleError)
    );
  }

  eliminarEmpleado(numeroDocumento: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/empleados/${numeroDocumento}`).pipe(
      catchError(this.handleError)
    );
  }

  listarRepartidores(): Observable<Repartidor[]> {
    return this.http.get<Repartidor[]>(`${this.baseUrl}/repartidores`).pipe(
      catchError(this.handleError)
    );
  }

  crearRepartidor(repartidor: Repartidor): Observable<Repartidor> {
    return this.http.post<Repartidor>(`${this.baseUrl}/repartidores`, repartidor).pipe(
      catchError(this.handleError)
    );
  }

  actualizarRepartidor(numeroDocumento: string, repartidor: Repartidor): Observable<Repartidor> {
    return this.http.put<Repartidor>(`${this.baseUrl}/repartidores/${numeroDocumento}`, repartidor).pipe(
      catchError(this.handleError)
    );
  }

  eliminarRepartidor(numeroDocumento: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/repartidores/${numeroDocumento}`).pipe(
      catchError(this.handleError)
    );
  }

  private handleError(error: HttpErrorResponse) {
    if (error.status === 0) {
      return throwError(() => new Error('No se pudo conectar con Spring Boot.'));
    }

    const message = error.error?.message || (typeof error.error === 'string' ? error.error : '');

    if (message) {
      return throwError(() => new Error(message));
    }

    return throwError(() => new Error('No se pudo completar la operación administrativa.'));
  }
}


