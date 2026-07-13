import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Book, Ejemplar } from './book';

@Injectable({
  providedIn: 'root'
})
export class BookService {
  private readonly baseUrl = environment.urlApi + 'libros';

  constructor(private http: HttpClient) { }

  list(filters: { search?: string; categoria?: string; disponibles?: boolean } = {}): Observable<Book[]> {
    let params = new HttpParams();

    if (filters.search) {
      params = params.set('search', filters.search);
    }

    if (filters.categoria) {
      params = params.set('categoria', filters.categoria);
    }

    if (filters.disponibles !== undefined) {
      params = params.set('disponibles', String(filters.disponibles));
    }

    return this.http.get<Book[]>(this.baseUrl, { params });
  }

  create(book: Book): Observable<Book> {
    return this.http.post<Book>(this.baseUrl, book);
  }

  uploadCover(file: File): Observable<{ imagenUrl: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ imagenUrl: string }>(`${this.baseUrl}/cover`, formData).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo subir la portada. Verifica que sea JPG o PNG y menor a 5 MB.');
        return throwError(() => new Error(message));
      })
    );
  }

  update(id: number, book: Book): Observable<Book> {
    return this.http.put<Book>(`${this.baseUrl}/${id}`, book);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  listCopies(id: number): Observable<Ejemplar[]> {
    return this.http.get<Ejemplar[]>(`${this.baseUrl}/${id}/ejemplares`);
  }

  addCopy(id: number, codigoBarras: string, ubicacion: string): Observable<Book> {
    return this.http.post<Book>(`${this.baseUrl}/${id}/ejemplares`, { codigoBarras, ubicacion });
  }

  updateCopy(idLibro: number, idEjemplar: number, copy: { codigoBarras: string; estado: string; ubicacion: string }): Observable<Ejemplar> {
    return this.http.put<Ejemplar>(`${this.baseUrl}/${idLibro}/ejemplares/${idEjemplar}`, copy);
  }
}


