import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { LoginComponent } from './auth/login/login.component';
import { RegisterComponent } from './auth/register/register.component';
import { VerifyEmailComponent } from './auth/verify-email/verify-email.component';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { EmployeeDashboardComponent } from './pages/employee-dashboard/employee-dashboard.component';
import { AdminDashboardComponent } from './pages/admin-dashboard/admin-dashboard.component';
import { RepartidorDashboardComponent } from './pages/repartidor-dashboard/repartidor-dashboard.component';

const routes: Routes = [
  {path:'',redirectTo:'/iniciar-sesion', pathMatch:'full'},
  {path:'inicio',component:DashboardComponent},
  {path:'empleado',component:EmployeeDashboardComponent},
  {path:'admin',component:AdminDashboardComponent},
  {path:'repartidor',component:RepartidorDashboardComponent},
  {path:'iniciar-sesion',component:LoginComponent},
  {path:'crear-cuenta',component:RegisterComponent},
  {path:'verificar-correo',component:VerifyEmailComponent},
  {path:'**',redirectTo:'/iniciar-sesion'}
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }


