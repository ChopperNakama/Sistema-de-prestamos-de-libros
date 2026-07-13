package com.biblioteca.models;

public class RepartidorDTO {
    private Integer idRepartidor;
    private String numeroDocumento;
    private String firstname;
    private String lastname;
    private String documentType;
    private String email;
    private String phone;
    private String fechaRegistro;

    public RepartidorDTO(Integer idRepartidor, String numeroDocumento, String firstname, String lastname,
                         String documentType, String email, String phone, String fechaRegistro) {
        this.idRepartidor = idRepartidor;
        this.numeroDocumento = numeroDocumento;
        this.firstname = firstname;
        this.lastname = lastname;
        this.documentType = documentType;
        this.email = email;
        this.phone = phone;
        this.fechaRegistro = fechaRegistro;
    }

    public Integer getIdRepartidor() { return idRepartidor; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public String getFirstname() { return firstname; }
    public String getLastname() { return lastname; }
    public String getDocumentType() { return documentType; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getFechaRegistro() { return fechaRegistro; }
}
