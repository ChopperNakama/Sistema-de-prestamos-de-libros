package com.biblioteca.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRequest {
    String numeroDocumento;
    String firstname;
    String lastname;
    String email;
    String phone;

    public String getFirstname() {
        return firstname;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public String getLastname() {
        return lastname;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }
}
