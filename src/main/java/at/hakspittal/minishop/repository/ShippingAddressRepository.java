package at.hakspittal.minishop.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import at.hakspittal.minishop.entity.ShippingAddress;

// interface statt class: die Methoden (save, findAll, ...) schreibt Spring selbst
// <ShippingAddress, Long> = welche Entity und welchen Datentyp die id hat
public interface ShippingAddressRepository extends JpaRepository<ShippingAddress, Long> {

}