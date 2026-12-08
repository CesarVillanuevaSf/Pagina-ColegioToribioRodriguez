package com.utp.Proyecto_ColegioToribio.repository;

import java.util.Optional;

import org.springframework.data.repository.Repository;

import com.utp.Proyecto_ColegioToribio.model.Usuario;

public interface UsuarioRepository extends Repository<Usuario, Integer>{
    Optional <Usuario> findByCorreoElectronico(String correoElectronico);
}
