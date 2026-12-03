package at.hakspittal.minishop.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import at.hakspittal.minishop.entity.ShippingAddress;

//siehe OrderRepo
public interface ShippingAddressRepository extends JpaRepository<ShippingAddress, Long> {

}