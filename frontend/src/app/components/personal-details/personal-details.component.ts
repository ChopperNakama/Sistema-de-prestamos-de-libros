import { Component } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { Usuario } from '../../services/auth/usuario';
import { UsuarioService } from '../../services/usuario/usuario.service';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-personal-details',
  templateUrl: './personal-details.component.html',
  styleUrls: ['./personal-details.component.css']
})
export class PersonalDetailsComponent  {
  errorMessage:String="";
  user?:Usuario;
  userLoginOn:boolean=false;
  editMode:boolean=false;

  registerForm=this.formBuilder.group({
    numeroDocumento:[''],
    lastname:['',Validators.required],
    firstname:['', Validators.required]
  })

  constructor(private userService:UsuarioService, private formBuilder:FormBuilder, private loginService:LoginService  ){
    this.userService.getUsuario(environment.userDocument).subscribe({
      next: (userData) => {
        this.user=userData;
        this.registerForm.controls.numeroDocumento.setValue(userData.numeroDocumento);
        this.registerForm.controls.firstname.setValue( userData.firstname);
        this.registerForm.controls.lastname.setValue( userData.lastname);
      },
      error: (errorData) => {
        this.errorMessage=errorData
      },
      complete: () => {
        console.info("Usuario Data ok");
      }
    })

    this.loginService.userLoginOn.subscribe({
      next:(userLoginOn) => {
        this.userLoginOn=userLoginOn;
      }
    })
    
  }

  get firstname()
  {
    return this.registerForm.controls.firstname;
  }

  get lastname()
  {
    return this.registerForm.controls.lastname;
  }

  savePersonalDetailsData()
  {
    if (this.registerForm.valid)
    {
      this.userService.actualizarUsuario(this.registerForm.value as unknown as Usuario).subscribe({
        next:() => {
          this.editMode=false;
          this.user=this.registerForm.value as unknown as Usuario;
        },
        error:(errorData)=> console.error(errorData)
      })
    }
  }

}


