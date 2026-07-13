import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { RepartidorDelivery, RepartidorEstado } from './repartidor';

@Injectable({
  providedIn: 'root'
})
export class RepartidorService {
  private readonly baseUrl = environment.urlApi + 'repartidor';

  constructor(private http: HttpClient) { }

  listarDeliveriesAprobados(): Observable<RepartidorDelivery[]> {
    return this.http.get<RepartidorDelivery[]>(`${this.baseUrl}/deliveries`).pipe(
      catchError(this.handleError)
    );
  }

  listarHistorialDeliveries(): Observable<RepartidorDelivery[]> {
    return this.http.get<RepartidorDelivery[]>(`${this.baseUrl}/deliveries/historial`).pipe(
      catchError(this.handleError)
    );
  }

  obtenerEstado(): Observable<RepartidorEstado> {
    return this.http.get<RepartidorEstado>(`${this.baseUrl}/estado`).pipe(
      catchError(this.handleError)
    );
  }

  marcarEnRuta(): Observable<RepartidorEstado> {
    return this.http.put<RepartidorEstado>(`${this.baseUrl}/estado/en-ruta`, {}).pipe(
      catchError(this.handleError)
    );
  }

  marcarEnBase(): Observable<RepartidorEstado> {
    return this.http.put<RepartidorEstado>(`${this.baseUrl}/estado/en-base`, {}).pipe(
      catchError(this.handleError)
    );
  }

  confirmarEntrega(idDelivery: number, codigoEntrega: string): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/deliveries/${idDelivery}/confirmar`, { codigoEntrega }).pipe(
      catchError(this.handleError)
    );
  }

  private handleError(error: HttpErrorResponse) {
    if (error.status === 0) {
      return throwError(() => new Error('No se pudo conectar con Spring Boot.'));
    }

    const message = error.error?.message || (typeof error.error === 'string' ? error.error : '');
    return throwError(() => new Error(message || 'No se pudieron cargar los deliveries.'));
  }
}
