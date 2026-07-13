package com.biblioteca.models;

import java.util.Collection;
import java.util.List;
import java.time.LocalDateTime;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name="usuario")
public class Usuario implements UserDetails {
    @Id
    @Basic
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "`id_usuario`", nullable = false)
    Integer idUsuario;
    @Column(name = "`numero_documento`", nullable = false, unique = true)
    String numeroDocumento;
    @Column(name = "`apellido`", nullable = false)
    String lastname;
    @Column(name = "`nombre`")
    String firstname;
    @Column(name = "`tipo_documento`")
    String documentType;
    @Column(name = "`correo`", unique = true)
    String email;
    @Column(name = "`telefono`")
    String phone;
    @Column(name = "`fecha_registro`", columnDefinition = "datetime(6) default current_timestamp(6)")
    LocalDateTime fechaRegistro;
    @Column(name = "`contrasena`")
    String password;
    @Column(name = "`rol`")
    @Enumerated(EnumType.STRING) 
    Role role;
    @Column(name = "`correo_verificado`", columnDefinition = "boolean default false")
    boolean emailVerified;

    @Override
    public String getUsername() {
        return numeroDocumento;
    }

    @Override
    public String getPassword() {
        return password;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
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

    public String getPhone() {
        return phone;
    }

    public void setUsername(String username) {
        this.numeroDocumento = username;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setFirstname(String firstname) {
        this.firstname = firstname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
      return List.of(new SimpleGrantedAuthority((role.name())));
    }
    @Override
    public boolean isAccountNonExpired() {
       return true;
    }
    @Override
    public boolean isAccountNonLocked() {
       return true;
    }
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
    @Override
    public boolean isEnabled() {
        return true;
    }
}

