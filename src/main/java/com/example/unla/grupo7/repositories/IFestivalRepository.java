package com.example.unla.grupo7.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.unla.grupo7.entities.Festival;

@Repository("festivalRepository")
public interface IFestivalRepository
        extends JpaRepository<Festival, Long> {

        
        @Query("""
       select f from Festival f
       where (:nombre is null or lower(f.nombre) like lower(concat('%', :nombre, '%')))
        and (:temporada is null or lower(f.temporada) like lower(concat('%', :temporada, '%')))       
        and (:activo is null or f.activo = :activo)
       order by f.fechaInicio
       """)
List<Festival> buscarConFiltros(@Param("nombre") String nombre,
                                @Param("temporada") String temporada,
                                @Param("activo") Boolean activo);

        
}