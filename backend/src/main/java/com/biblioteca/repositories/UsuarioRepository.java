package com.biblioteca.repositories;
import com.biblioteca.models.*;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario,Integer> {
    Optional<Usuario> findByNumeroDocumento(String numeroDocumento); 
    Optional<Usuario> findByEmail(String email); 
    long countByRole(Role role);
    
    @Modifying()
    @Query("update Usuario u set u.firstname=:firstname, u.lastname=:lastname, u.email=:email, u.phone=:phone where u.numeroDocumento = :numeroDocumento")
    void actualizarUsuario(
            @Param(value = "numeroDocumento") String numeroDocumento,
            @Param(value = "firstname") String firstname,
            @Param(value = "lastname") String lastname,
            @Param(value = "email") String email,
            @Param(value = "phone") String phone
    );

}

