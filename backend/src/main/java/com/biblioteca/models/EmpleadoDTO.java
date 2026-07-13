package com.biblioteca.models;

public class EmpleadoDTO {
    private String numeroDocumento;
    private String firstname;
    private String lastname;
    private String documentType;
    private String email;
    private String phone;
    private String cargo;
    private String fechaRegistro;

    public EmpleadoDTO(String numeroDocumento, String firstname, String lastname, String documentType, String email, String phone, String cargo, String fechaRegistro) {
        this.numeroDocumento = numeroDocumento;
        this.firstname = firstname;
        this.lastname = lastname;
        this.documentType = documentType;
        this.email = email;
        this.phone = phone;
        this.cargo = cargo;
        this.fechaRegistro = fechaRegistro;
    }

    public String getNumeroDocumento() { return numeroDocumento; }
    public String getFirstname() { return firstname; }
    public String getLastname() { return lastname; }
    public String getDocumentType() { return documentType; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCargo() { return cargo; }
    public String getFechaRegistro() { return fechaRegistro; }
}

