import { HttpEvent, HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { LoginService } from './login.service';

@Injectable({
  providedIn: 'root'
})
export class JwtInterceptorService implements HttpInterceptor {

  constructor(private loginService:LoginService) { }

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    let token:String=this.loginService.userToken;

    if (token!=""){
      const headers: { [name: string]: string } = {
        'Accept': 'application/json',
        'Authorization': `Bearer ${token}`,
      };

      if (!(req.body instanceof FormData)) {
        headers['Content-Type'] = 'application/json; charset=utf-8';
      }

      req=req.clone({ setHeaders: headers });
    }
    return next.handle(req);
  }
}


