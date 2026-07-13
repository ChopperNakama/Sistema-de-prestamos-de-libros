import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-verify-email',
  templateUrl: './verify-email.component.html',
  styleUrls: ['./verify-email.component.css']
})
export class VerifyEmailComponent implements OnInit {
  loading = true;
  success = false;
  message = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private http: HttpClient
  ) {}

  ngOnInit(): void {
    const token = this.route.snapshot.queryParamMap.get('token');
    if (!token) {
      this.loading = false;
      this.message = 'Token de verificación inválido.';
      return;
    }

    this.http.get<{message: string}>(environment.urlHost + 'auth/verify-email', {
      params: { token }
    }).subscribe({
      next: (response) => {
        this.loading = false;
        this.success = true;
        this.message = response.message || 'Correo verificado correctamente.';
      },
      error: (error) => {
        this.loading = false;
        this.message = error.error?.message || error.error || 'El enlace de verificación es inválido o ha expirado.';
      }
    });
  }

  goToLogin(): void {
    this.router.navigateByUrl('/iniciar-sesion');
  }
}
