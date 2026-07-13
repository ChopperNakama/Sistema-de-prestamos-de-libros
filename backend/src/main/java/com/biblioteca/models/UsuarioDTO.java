package com.biblioteca.models;

public class UsuarioDTO {
    String numeroDocumento;
    String firstname;
    String lastname;
    String documentType;
    String email;
    String phone;
    String fechaRegistro;

    public UsuarioDTO(String numeroDocumento, String firstname, String lastname, String documentType, String email, String phone, String fechaRegistro) {
        this.numeroDocumento = numeroDocumento;
        this.firstname = firstname;
        this.lastname = lastname;
        this.documentType = documentType;
        this.email = email;
        this.phone = phone;
        this.fechaRegistro = fechaRegistro;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public String getFirstname() {
        return firstname;
    }

    public String getLastname() {
        return lastname;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getFechaRegistro() {
        return fechaRegistro;
    }
}

