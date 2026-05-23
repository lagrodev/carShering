package org.example.carshering.util;

import org.example.carshering.fleet.api.dto.request.create.CreateCarRequest;
import org.example.carshering.fleet.domain.valueobject.CarStateType;
import org.example.carshering.fleet.infrastructure.persistence.entity.*;
import org.example.carshering.identity.api.dto.request.CreateDocumentRequest;
import org.example.carshering.fleet.api.dto.request.update.UpdateCarRequest;
import org.example.carshering.fleet.api.dto.request.update.UpdateCarStateRequest;
import org.example.carshering.identity.api.dto.request.UpdateDocumentRequest;
import org.example.carshering.fleet.api.dto.responce.CarDetailResponse;
import org.example.carshering.fleet.api.dto.responce.CarStateResponse;
import org.example.carshering.identity.infrastructure.persistence.entity.ClientJpaEntity;
import org.example.carshering.identity.infrastructure.persistence.entity.DocumentJpaEntity;
import org.example.carshering.identity.infrastructure.persistence.entity.DocumentType;
import org.example.carshering.identity.infrastructure.persistence.entity.Role;
import org.example.carshering.rental.api.dto.response.ContractResponse;
import org.example.carshering.identity.api.dto.response.DocumentResponse;
import org.example.carshering.rental.infrastructure.persistence.entity.ContractJpaEntity;
import org.example.carshering.rental.infrastructure.persistence.entity.RentalState;
import org.springframework.boot.test.context.TestConfiguration;

import java.time.LocalDate;
import java.time.LocalDateTime;

@TestConfiguration
public class DataUtils {

    public static CarState getCarStateNEWSTATEPersisted(String status) {
        return CarState.builder().status(status).build();
    }

    public static DocumentType getDocumentTypePersisted(String status) {
        return DocumentType.builder().name(status).build();
    }

    public static CarDetailResponse carDetailResponsePersisted() {
        return CarDetailResponse.builder()
                .id(1L)
                .vin("JOHNDOE")
                .gosNumber("1123")
                .status("AVAILABLE")
                .rent(10.0)
                .build();
    }

    public static DocumentResponse documentResponsePersisted(String documentType, String series, String number, String issuingAuthority, boolean vera) {
        return DocumentResponse.builder()
                .id(1L)
                .series(series)
                .issuingAuthority(issuingAuthority)
                .documentType(documentType)
                .number(number)
                .verified(vera)

                .build();
    }

    // <!-- contract methods -->
    public static ContractResponse contractResponsePersisted() {
        return new ContractResponse(
                1L,
                1000.0,
                "Toyota",
                "Camry",
                "SEDAN",
                "ECONOMY",
                2020,
                "Ivanov",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(10),
                "VIN123456",
                "A123BC",
                "PENDING"
        );
    }

    public static ContractResponse contractResponseConfirmed() {
        return new ContractResponse(
                1L,
                1000.0,
                "Toyota",
                "Camry",
                "SEDAN",
                "ECONOMY",
                2020,
                "Ivanov",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(10),
                "VIN123456",
                "A123BC",
                "CONFIRMED"
        );
    }

    public static ContractResponse contractResponseCancelled() {
        return new ContractResponse(
                2L,
                2000.0,
                "BMW",
                "X5",
                "SUV",
                "PREMIUM",
                2021,
                "Petrov",
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(15),
                "VIN789012",
                "B456CD",
                "CANCELLED"
        );
    }

    public Car getJohnDoeTransient(CarState state, CarModel model) {

        return Car.builder()
                .state(state)
                .model(model)
                .yearOfIssue(2020)
                .rent(10.)
                .vin("JOHNDOE")
                .gosNumber("1123")
                .build();
    }

    public Car getJohnDoeTransient(CarState state, CarModel model, String vin, String gosNumber, int yearOfIssue, Double rent) {

        return Car.builder()
                .state(state)
                .model(model)
                .yearOfIssue(yearOfIssue)
                .rent(rent)
                .vin(vin)
                .gosNumber(gosNumber)
                .build();
    }


    public Car getFrankJonesTransient(CarState state, CarModel model) {
        return Car.builder()
                .state(state)
                .model(model)
                .yearOfIssue(2020)
                .rent(10.)
                .vin("FRANKJONES")
                .gosNumber("1124")
                .build();
    }

    public Car getMikeSmithTransient(CarState state, CarModel model) {
        return Car.builder()
                .state(state)
                .model(model)
                .yearOfIssue(2020)
                .rent(10.)
                .vin("MIKESMITH")
                .gosNumber("1125")
                .build();
    }

    public CarModel getCarModelSEDAN(Brand brand, Model model, CarClass carClass) {
        return CarModel.builder()
                .brand(brand)
                .model(model)
                .bodyType("SEDAN")
                .carClass(carClass)
                .deleted(false)
                .build();
    }

    public CarModel getCarModelBody(Brand brand, Model model, CarClass carClass, String bodyType) {
        return CarModel.builder()
                .brand(brand)
                .model(model)
                .bodyType(bodyType)
                .carClass(carClass)
                .deleted(false)
                .build();
    }

    public Car getJohnDoePersisted(CarState state, CarModel model) {
        return Car.builder()
                .id(1L)
                .state(state)
                .model(model)
                .yearOfIssue(2020)
                .rent(10.)
                .vin("JOHNDOE")
                .gosNumber("1123")
                .build();
    }

    public Car getMikeSmithPersisted(CarState state, CarModel model) {


        return Car.builder()
                .id(1L)
                .state(state)
                .model(model)
                .yearOfIssue(2020)
                .rent(10.)
                .vin("MIKESMITH")
                .gosNumber("1123")
                .build();
    }

    public Car getFrankJonesPersisted(CarState state, CarModel model) {


        return Car.builder()
                .id(1L)
                .state(state)
                .model(model)
                .yearOfIssue(2020)
                .rent(10.)
                .vin("JOHNDOE")
                .gosNumber("1125")
                .build();
    }

    public Car getCarWithSpecificAttributes(
            String vin, String gosNumber, int year, CarState carState, CarModel carModel) {
        return Car.builder()
                .state(carState)
                .model(carModel)
                .yearOfIssue(year)
                .rent(15.0)
                .vin(vin)
                .gosNumber(gosNumber)
                .build();
    }

    public Car getOldCarTransient(CarState state, CarModel model) {

        model.setBodyType("HATCHBACK");

        return Car.builder()
                .state(state)
                .model(model)
                .yearOfIssue(1999)
                .rent(5.0)
                .vin("OLDCARVIN")
                .gosNumber("1999")
                .build();
    }

    public Car getFutureCarTransient(CarState state, CarModel model) {

        model.setBodyType("COUPE");


        return Car.builder()
                .state(state)
                .model(model)
                .yearOfIssue(2030)
                .rent(50.0)
                .vin("FUTURECARVIN")
                .gosNumber("2030")
                .build();
    }

    // <!-- brand methods --!>
    public Brand getBrandTransient() {
        return Brand.builder()
                .name("TransientBrand")
                .build();
    }

    // <!-- car state methods --!>

    public Brand getBrandTransient(String brandName) {
        return Brand.builder()
                .name(brandName)
                .build();
    }

    public Brand getBrandPersisted() {
        return Brand.builder()
                .id(1L)
                .name("PersistedBrand")
                .build();
    }

    public CarClass getCarClassTransient() {
        return CarClass.builder()
                .name("TransientCarClass")
                .build();
    }

    public CarClass getCarClassTransient(String className) {
        return CarClass.builder()
                .name(className)
                .build();
    }

    public CarClass getCarClassPersisted() {
        return CarClass.builder()
                .id(1L)
                .name("PersistedCarClass")
                .build();
    }

    public CarState getCarStateTransient() {
        return CarState.builder()
                .status("Available")
                .build();
    }

    public CarStateResponse getCarStateResponse() {
        return CarStateResponse.builder()
                .id(1L)
                .status("Available")
                .build();
    }

    public UpdateCarStateRequest getCarStateRequest() {
        return UpdateCarStateRequest.builder()
                .stateName("Available")
                .build();
    }

    public UpdateCarStateRequest getCarStateRequest(String stateName) {
        return UpdateCarStateRequest.builder()
                .stateName(stateName)
                .build();
    }

    public CarState getCarStateTransient(String stateName) {
        return CarState.builder()
                .status(stateName)
                .build();
    }

    public CarState getCarStatePersisted() {
        return CarState.builder()
                .id(1L)
                .status("Available")
                .build();
    }

    public CarState getCarStatePersisted(String s) {
        return CarState.builder()
                .id(1L)
                .status(s)
                .build();
    }

    // <!-- model name methods --!>
    public Model getModelNameTransient() {
        return Model.builder()
                .name("TransientModelName")
                .build();
    }

    public Model getModelNameTransient(String modelName) {
        return Model.builder()
                .name(modelName)
                .build();
    }

    public Model getModelNamePersisted() {
        return Model.builder()
                .id(1L)
                .name("PersistedModelName")
                .build();
    }

    // <!-- document type methods -->
    public DocumentType getDocumentTypeTransient() {
        return DocumentType.builder()
                .name("TransientDocType")
                .build();
    }

    public DocumentType getDocumentTypePersisted() {
        return DocumentType.builder()
                .id(1L)
                .name("PersistedDocType")
                .build();
    }

    // <!-- role methods -->
    public Role getRoleTransient() {
        return Role.builder()
                .name("TransientRole")
                .build();
    }

    public Role getRolePersisted() {
        return Role.builder()
                .id(1L)
                .name("PersistedRole")
                .build();
    }

    // <!-- rental state methods -->
    public RentalState getRentalStateTransient() {
        return RentalState.builder()
                .name("TransientRentalState")
                .build();
    }

    public RentalState getRentalStatePersisted() {
        return RentalState.builder()
                .id(1L)
                .name("PersistedRentalState")
                .build();
    }

    public ClientJpaEntity createUniqueClient(String prefix) {
        long unique = System.nanoTime() % 100000;
        return ClientJpaEntity.builder()
                .firstName("First")
                .lastName("Last")
                .login(org.example.carshering.identity.domain.valueobject.user.Login.of(prefix + "_u" + unique))
                .email(org.example.carshering.identity.domain.valueobject.user.Email.of(prefix + unique + "@example.com"))
                .phone(org.example.carshering.identity.domain.valueobject.user.Phone.of("+79001" + String.format("%06d", unique)))
                .deleted(false)
                .banned(false)
                .build();
    }

    // ---- RENTAL STATE ----
    public RentalState getRentalState(String name) {
        return RentalState
                .builder()
                .name(name)
                .build();
    }

    // ---- CONTRACT ----
    public ContractJpaEntity createContract(Long clientId, Long carId,
                                            org.example.carshering.rental.domain.valueobject.RentalStateType state,
                                            LocalDate start, LocalDate end) {
        return ContractJpaEntity.builder()
                .clientId(clientId)
                .carId(carId)
                .state(state)
                .period(org.example.carshering.rental.domain.valueobject.RentalPeriod.of(
                        start.atStartOfDay(), end.atStartOfDay()))
                .totalCost(org.example.carshering.common.domain.valueobject.Money.rubles(100.0))
                .comment("cmt")
                .build();
    }

    public ContractJpaEntity createContractWithDateTime(Long clientId, Long carId,
                                                        org.example.carshering.rental.domain.valueobject.RentalStateType state,
                                                        LocalDateTime start, LocalDateTime end) {
        return ContractJpaEntity.builder()
                .clientId(clientId)
                .carId(carId)
                .state(state)
                .period(org.example.carshering.rental.domain.valueobject.RentalPeriod.of(start, end))
                .totalCost(org.example.carshering.common.domain.valueobject.Money.rubles(100.0))
                .comment("cmt")
                .build();
    }

    public CreateCarRequest createCarRequestTransient() {
        return CreateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("1123")
                .vin("JOHNDOE")
                .rent(java.math.BigDecimal.valueOf(10.0))
                .build();
    }

    public UpdateCarRequest updateCarRequestTransient() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("1123")
                .vin("JOHNDOE")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestNeverUsedTransient() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("2025")
                .vin("ZOV2025")
                .rent(10.0)
                .build();
    }

    public Car getNeverUsedTransient(CarStateType state, Long modelId) {
        return Car.builder()
                .id(1L)
                .state(state)
                .model(new org.example.carshering.fleet.domain.valueobject.id.ModelId(modelId))
                .yearOfIssue(org.example.carshering.fleet.domain.valueobject.Year.of(2020))
                .dailyRate(org.example.carshering.common.domain.valueobject.Money.rubles(10.0))
                .vin(org.example.carshering.fleet.domain.valueobject.Vin.of("1HGBH41JXMN109186"))
                .gosNumber(org.example.carshering.fleet.domain.valueobject.GosNumber.of("А123ВС777"))
                .build();
    }

    public UpdateCarRequest updateCarRequest() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("1123")
                .vin("JOHNDOE")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestForVin() {
        return UpdateCarRequest.builder()

                .vin("JOHNDOE")
                .rent(50.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithoutModelId() {
        return UpdateCarRequest.builder()
                .modelId(null)
                .yearOfIssue(2021)
                .gosNumber("1123")
                .vin("JOHNDOE")
                .rent(15.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithBlankVin() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("1123")
                .vin("   ")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithBlankGosNumber() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("   ")
                .vin("JOHNDOE")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithBlankVinAndGosNumber() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("   ")
                .vin("   ")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithEmptyVin() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("1123")
                .vin("")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithEmptyGosNumber() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("")
                .vin("JOHNDOE")
                .rent(10.0)
                .build();
    }

    public UpdateCarRequest updateCarRequestWithNullVin() {
        return UpdateCarRequest.builder()
                .modelId(1L)
                .yearOfIssue(2020)
                .gosNumber("1123")
                .vin(null)
                .rent(10.0)
                .build();
    }

    public ClientJpaEntity createAndSaveClient(String login, String email, boolean banned) {
        return ClientJpaEntity.builder()
                .firstName("First")
                .lastName("Last")
                .login(org.example.carshering.identity.domain.valueobject.user.Login.of(login))
                .password(org.example.carshering.identity.domain.valueobject.user.Password.ofEncoded("TestPass1"))
                .email(org.example.carshering.identity.domain.valueobject.user.Email.of(email))
                .phone(org.example.carshering.identity.domain.valueobject.user.Phone.of("+79001234567"))
                .banned(banned)
                .build();
    }

    public DocumentJpaEntity createAndSaveDocument(Long clientId, DocumentType docType, String series, String number) {
        return DocumentJpaEntity.builder()
                .documentType(new org.example.carshering.identity.domain.valueobject.document.DocumentTypeId(docType.getId()))
                .series(org.example.carshering.identity.domain.valueobject.document.DocumentSeries.of(series))
                .number(org.example.carshering.identity.domain.valueobject.document.DocumentNumber.of(number))
                .dateOfIssue(org.example.carshering.fleet.domain.valueobject.DateOfIssue.of(LocalDate.now().minusDays(1)))
                .issuingAuthority(org.example.carshering.fleet.domain.valueobject.IssuingAuthority.of("Authority Test"))
                .clientId(clientId)
                .verified(false)
                .deleted(false)
                .build();
    }

    public ClientJpaEntity createAndSaveClient(String login, String email) {
        return ClientJpaEntity.builder()
                .firstName("First")
                .lastName("Last")
                .login(org.example.carshering.identity.domain.valueobject.user.Login.of(login))
                .password(org.example.carshering.identity.domain.valueobject.user.Password.ofEncoded("TestPass1"))
                .email(org.example.carshering.identity.domain.valueobject.user.Email.of(email))
                .phone(org.example.carshering.identity.domain.valueobject.user.Phone.of("+79001234567"))
                .build();
    }


    public ClientJpaEntity createAndSaveClient(String firstName, String lastName,
                                               String login, String phone, String email, Role role, String password) {
        return ClientJpaEntity.builder()
                .firstName(firstName)
                .lastName(lastName)
                .login(org.example.carshering.identity.domain.valueobject.user.Login.of(login))
                .phone(org.example.carshering.identity.domain.valueobject.user.Phone.of(phone))
                .email(org.example.carshering.identity.domain.valueobject.user.Email.of(email))
                .role(role != null ? new org.example.carshering.identity.domain.valueobject.role.RoleId(role.getId()) : null)
                .password(org.example.carshering.identity.domain.valueobject.user.Password.ofEncoded(password))
                .build();
    }


    public DocumentType createAndSaveDocumentType(String name) {
        DocumentType dt = DocumentType.builder().name(name).build();
        return dt;
    }

    public CreateDocumentRequest createDocumentRequestTransient(String series, String number, String issuingAuthority) {
        return CreateDocumentRequest.builder()
                .documentTypeId(1L)
                .series(series)
                .number(number)
                .dateOfIssue(LocalDate.now())
                .issuingAuthority(issuingAuthority)
                .build();
    }

    public DocumentJpaEntity createDocumentTransient(Long clientId, DocumentType documentType, String series, String number, String issuingAuthority, boolean vera) {
        return DocumentJpaEntity.builder()
                .documentType(new org.example.carshering.identity.domain.valueobject.document.DocumentTypeId(documentType.getId()))
                .series(org.example.carshering.identity.domain.valueobject.document.DocumentSeries.of(series))
                .number(org.example.carshering.identity.domain.valueobject.document.DocumentNumber.of(number))
                .dateOfIssue(org.example.carshering.fleet.domain.valueobject.DateOfIssue.of(LocalDate.now().minusDays(1)))
                .verified(vera)
                .clientId(clientId)
                .issuingAuthority(org.example.carshering.fleet.domain.valueobject.IssuingAuthority.of(issuingAuthority))
                .build();
    }

    public DocumentJpaEntity createDocumentTransient(String series, String number, String issuingAuthority, boolean vera) {
        return DocumentJpaEntity.builder()
                .series(org.example.carshering.identity.domain.valueobject.document.DocumentSeries.of(series))
                .number(org.example.carshering.identity.domain.valueobject.document.DocumentNumber.of(number))
                .dateOfIssue(org.example.carshering.fleet.domain.valueobject.DateOfIssue.of(LocalDate.now().minusDays(1)))
                .verified(vera)
                .issuingAuthority(org.example.carshering.fleet.domain.valueobject.IssuingAuthority.of(issuingAuthority))
                .build();
    }

    public DocumentJpaEntity createDocumentPersisted(Long clientId, DocumentType documentType, String series, String number, String issuingAuthority, boolean vera) {
        return DocumentJpaEntity.builder()
                .id(1L)
                .documentType(new org.example.carshering.identity.domain.valueobject.document.DocumentTypeId(documentType.getId()))
                .series(org.example.carshering.identity.domain.valueobject.document.DocumentSeries.of(series))
                .number(org.example.carshering.identity.domain.valueobject.document.DocumentNumber.of(number))
                .dateOfIssue(org.example.carshering.fleet.domain.valueobject.DateOfIssue.of(LocalDate.now().minusDays(1)))
                .verified(vera)
                .clientId(clientId)
                .issuingAuthority(org.example.carshering.fleet.domain.valueobject.IssuingAuthority.of(issuingAuthority))
                .build();
    }

    public UpdateDocumentRequest createUpdateDocumentRequest(String series, String number, String auto) {
        return UpdateDocumentRequest.builder()
                .series(series)
                .number(number)
                .issuingAuthority(auto)
                .dateOfIssue(LocalDate.now())
                .build();
    }
}

