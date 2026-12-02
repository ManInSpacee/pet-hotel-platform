package ru.mirea.pethotel.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.pethotel.backend.dto.CreateOwnerRequest;
import ru.mirea.pethotel.backend.dto.CreatePetRequest;
import ru.mirea.pethotel.backend.dto.OwnerResponse;
import ru.mirea.pethotel.backend.dto.UpdateOwnerRequest;
import ru.mirea.pethotel.backend.service.OwnerService;
import ru.mirea.pethotel.backend.service.PetService;

import java.util.List;

@RestController
@RequestMapping("/api/owners")
class OwnerController {
    private final OwnerService ownerService;
    private final PetService petService;

    OwnerController(OwnerService ownerService, PetService petService) {
        this.ownerService = ownerService;
        this.petService = petService;
    }

    @GetMapping
    public List<OwnerResponse> getAllOwners() {
        return ownerService.getAll().stream().map(OwnerResponse::from).toList();
    }

    @GetMapping("/{id}")
    public OwnerResponse getOwnerById(@PathVariable Long id) {
        return OwnerResponse.from(ownerService.getById(id));
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public OwnerResponse createOwner(@Valid @RequestBody CreateOwnerRequest request) {
        return OwnerResponse.from(ownerService.create(request.login(), request.fullName(), request.phone()));
    }

    @PutMapping(value = "/{id}")
    public OwnerResponse updateOwnerById(@PathVariable Long id, @Valid @RequestBody UpdateOwnerRequest request){
        return OwnerResponse.from(ownerService.update(id, request.login(), request.fullName(), request.phone()));
    }

}
