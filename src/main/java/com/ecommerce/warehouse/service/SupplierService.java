package com.ecommerce.warehouse.service;

import com.ecommerce.warehouse.dto.SupplierRequestDTO;
import com.ecommerce.warehouse.entity.Supplier;
import com.ecommerce.warehouse.exception.DuplicateResourceException;
import com.ecommerce.warehouse.exception.ResourceNotFoundException;
import com.ecommerce.warehouse.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public List<Supplier> getAllSuppliers(String originCountry) {
        return supplierRepository.findAll(originCountry);
    }

    public Supplier getSupplierById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhà cung cấp với id = " + id));
    }

    public Supplier createSupplier(SupplierRequestDTO request) {
        String taxCode = request.getTaxCode().trim();
        if (supplierRepository.existsByTaxCode(taxCode, null)) {
            throw new DuplicateResourceException("Mã số thuế '" + taxCode + "' đã tồn tại");
        }
        Supplier supplier = mapToEntity(request, taxCode);
        return supplierRepository.insert(supplier);
    }

    public Supplier updateSupplier(Long id, SupplierRequestDTO request) {
        getSupplierById(id);
        String taxCode = request.getTaxCode().trim();
        if (supplierRepository.existsByTaxCode(taxCode, id)) {
            throw new DuplicateResourceException("Mã số thuế '" + taxCode + "' đã được sử dụng bởi nhà cung cấp khác");
        }
        Supplier supplier = mapToEntity(request, taxCode);
        return supplierRepository.update(id, supplier);
    }

    public void deleteSupplier(Long id) {
        getSupplierById(id);
        supplierRepository.deleteById(id);
    }

    private Supplier mapToEntity(SupplierRequestDTO request, String taxCode) {
        return Supplier.builder()
                .name(request.getName().trim())
                .taxCode(taxCode)
                .originCountry(request.getOriginCountry().trim())
                .contactPerson(request.getContactPerson())
                .phone(request.getPhone().trim())
                .email(request.getEmail())
                .address(request.getAddress())
                .build();
    }
}
