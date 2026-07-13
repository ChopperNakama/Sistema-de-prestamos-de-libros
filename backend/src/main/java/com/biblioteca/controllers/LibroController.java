package com.biblioteca.controllers;
import com.biblioteca.services.*;
import com.biblioteca.models.*;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/libros")
public class LibroController {
    private final LibroService libroService;

    public LibroController(LibroService libroService) {
        this.libroService = libroService;
    }

    @GetMapping
    public ResponseEntity<List<LibroResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false, defaultValue = "false") Boolean disponibles
    ) {
        return ResponseEntity.ok(libroService.list(search, categoria, disponibles));
    }

    @PostMapping
    public ResponseEntity<LibroResponse> create(@RequestBody LibroRequest request) {
        return ResponseEntity.ok(libroService.create(request));
    }

    @PostMapping("{id}/ejemplares")
    public ResponseEntity<LibroResponse> addEjemplares(@PathVariable Integer id, @RequestBody EjemplarRequest request) {
        return ResponseEntity.ok(libroService.addEjemplares(id, request));
    }

    @GetMapping("{id}/ejemplares")
    public ResponseEntity<List<EjemplarResponse>> listEjemplares(@PathVariable Integer id) {
        return ResponseEntity.ok(libroService.listEjemplares(id));
    }

    @PutMapping("{id}/ejemplares/{idEjemplar}")
    public ResponseEntity<EjemplarResponse> updateEjemplar(
            @PathVariable Integer id,
            @PathVariable Integer idEjemplar,
            @RequestBody EjemplarRequest request
    ) {
        return ResponseEntity.ok(libroService.updateEjemplar(id, idEjemplar, request));
    }

    @PostMapping("cover")
    public ResponseEntity<Map<String, String>> uploadCover(@RequestParam("file") MultipartFile file) {
        String path = libroService.uploadCover(file);
        String imageUrl = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path(path)
                .toUriString();
        return ResponseEntity.ok(Map.of("imagenUrl", imageUrl));
    }

    @PutMapping("{id}")
    public ResponseEntity<LibroResponse> update(@PathVariable Integer id, @RequestBody LibroRequest request) {
        return ResponseEntity.ok(libroService.update(id, request));
    }

    @DeleteMapping("{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        libroService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

