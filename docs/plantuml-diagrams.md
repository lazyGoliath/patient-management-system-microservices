# Patient Management System - PlantUML Low-Level Diagrams

This document contains comprehensive PlantUML diagrams for the Patient Management microservices architecture.

---

## Table of Contents
1. [System Architecture Overview](#1-system-architecture-overview)
2. [Component Diagram](#2-component-diagram)
3. [Patient Service - Class Diagram](#3-patient-service---class-diagram)
4. [Billing Service - Class Diagram](#4-billing-service---class-diagram)
5. [Analytics Service - Class Diagram](#5-analytics-service---class-diagram)
6. [API Gateway - Class Diagram](#6-api-gateway---class-diagram)
7. [Entity Relationship Diagram](#7-entity-relationship-diagram)
8. [Sequence Diagrams](#8-sequence-diagrams)
9. [gRPC Communication Diagram](#9-grpc-communication-diagram)
10. [Kafka Event Flow Diagram](#10-kafka-event-flow-diagram)
11. [Package Diagram](#11-package-diagram)
12. [Deployment Diagram](#12-deployment-diagram)

---

## 1. System Architecture Overview

```plantuml
@startuml System_Architecture_Overview
!theme plain
skinparam componentStyle rectangle

title Patient Management System - Architecture Overview

actor "Client" as client

cloud "API Gateway" as gateway {
    [API Gateway\n(Port: 4004)] as api_gw
}

package "Microservices" {
    package "Patient Service (Port: 4000)" as ps {
        [REST API\nController] as ps_rest
        [Patient Service] as ps_svc
        [Patient Repository] as ps_repo
        database "PostgreSQL/H2" as ps_db
    }
    
    package "Billing Service (Port: 4001)" as bs {
        [gRPC Server\n(Port: 9001)] as bs_grpc
        [Billing Service] as bs_svc
    }
    
    package "Analytics Service (Port: 4002)" as as {
        [Kafka Consumer] as as_kafka
        [Analytics Service] as as_svc
    }
}

queue "Apache Kafka" as kafka {
    [patient-event\ntopic] as topic
}

client --> api_gw : HTTP REST
api_gw --> ps_rest : Route /api/patients/**
ps_rest --> ps_svc
ps_svc --> ps_repo
ps_repo --> ps_db
ps_svc --> bs_grpc : gRPC
ps_svc --> topic : Produce Event
topic --> as_kafka : Consume Event
as_kafka --> as_svc

@enduml
```

---

## 2. Component Diagram

```plantuml
@startuml Component_Diagram
!theme plain
skinparam componentStyle uml2

title Patient Management System - Component Diagram

package "api-gateway" {
    [ApiGatewayApplication] as ApiGW
    component "Spring Cloud Gateway" as SCG
    ApiGW --> SCG
}

package "patient-service" {
    [PatientServiceApplication] as PSApp
    
    package "Controller Layer" {
        [PatientController] as PC
    }
    
    package "Service Layer" {
        [PatientService] as PS
    }
    
    package "Repository Layer" {
        [PatientRepository] as PR
    }
    
    package "Model Layer" {
        [Patient] as PM
    }
    
    package "DTO Layer" {
        [PatientRequestDto] as PRqDto
        [PatientResponseDto] as PRsDto
    }
    
    package "Mapper" {
        [PatientMapper] as PMap
    }
    
    package "Exception Layer" {
        [GlobalExceptionHandler] as GEH
        [EmailAlreadyExistsException] as EAE
        [PatientNotFoundException] as PNF
    }
    
    package "gRPC Client" {
        [BillingServiceGrpcClient] as BSGC
    }
    
    package "Kafka" {
        [KafkaProducer] as KP
    }
}

package "billing-service" {
    [BillingServiceApplication] as BSApp
    
    package "gRPC Server" {
        [BillingGrpcService] as BGS
    }
}

package "analytics-service" {
    [AnalyticsServiceApplication] as ASApp
    
    package "Kafka Consumer" {
        [KafkaConsumer] as KC
    }
}

' Relationships within patient-service
PC --> PS : uses
PS --> PR : uses
PS --> BSGC : uses
PS --> KP : uses
PS --> PMap : uses
PR --> PM : manages
PMap --> PM : converts
PMap --> PRqDto : converts from
PMap --> PRsDto : converts to
GEH --> EAE : handles
GEH --> PNF : handles

' Inter-service communication
SCG --> PC : routes to
BSGC --> BGS : gRPC call
KP --> KC : Kafka event

@enduml
```

---

## 3. Patient Service - Class Diagram

```plantuml
@startuml Patient_Service_Class_Diagram
!theme plain
skinparam classAttributeIconSize 0

title Patient Service - Detailed Class Diagram

package "com.pm.patientservice" {
    
    class PatientServiceApplication {
        + {static} main(String[] args): void
    }
}

package "com.pm.patientservice.controller" {
    
    class PatientController <<@RestController>> {
        - patientService: PatientService
        --
        + PatientController(patientService: PatientService)
        + getAllPatients(): ResponseEntity<List<PatientResponseDto>>
        + createPatient(patientRequestDto: PatientRequestDto): ResponseEntity<PatientResponseDto>
        + updatePatient(id: UUID, patientRequestDto: PatientRequestDto): ResponseEntity<PatientResponseDto>
        + deletePatient(id: UUID): ResponseEntity<Void>
    }
}

package "com.pm.patientservice.service" {
    
    class PatientService <<@Service>> {
        - patientRepository: PatientRepository
        - billingServiceGrpcClient: BillingServiceGrpcClient
        - kafkaProducer: KafkaProducer
        --
        + PatientService(patientRepository: PatientRepository, billingServiceGrpcClient: BillingServiceGrpcClient, kafkaProducer: KafkaProducer)
        + getPatients(): List<PatientResponseDto>
        + createPatient(patientRequestDto: PatientRequestDto): PatientResponseDto
        + updatePatient(id: UUID, patientRequestDto: PatientRequestDto): PatientResponseDto
        + deletePatient(id: UUID): void
    }
}

package "com.pm.patientservice.repository" {
    
    interface PatientRepository <<@Repository>> {
        + existsByEmail(email: String): boolean
    }
    
    interface JpaRepository<T, ID> {
        + findAll(): List<T>
        + findById(id: ID): Optional<T>
        + save(entity: T): T
        + deleteById(id: ID): void
    }
}

package "com.pm.patientservice.Model" {
    
    class Patient <<@Entity>> {
        - id: UUID <<@Id, @GeneratedValue>>
        - name: String <<@NotNull>>
        - email: String <<@NotNull, @Email, @Column(unique)>>
        - address: String <<@NotNull>>
        - dateOfBirth: LocalDate <<@NotNull>>
        - registeredDate: LocalDate <<@NotNull>>
        --
        + getId(): UUID
        + setId(id: UUID): void
        + getName(): String
        + setName(name: String): void
        + getEmail(): String
        + setEmail(email: String): void
        + getAddress(): String
        + setAddress(address: String): void
        + getDateOfBirth(): LocalDate
        + setDateOfBirth(dateOfBirth: LocalDate): void
        + getRegisteredDate(): LocalDate
        + setRegisteredDate(registeredDate: LocalDate): void
    }
}

package "com.pm.patientservice.dto" {
    
    class PatientRequestDto {
        - name: String <<@NotNull, @Size(max=100)>>
        - email: String <<@NotBlank, @Email>>
        - address: String <<@NotBlank>>
        - dateOfBirth: String <<@NotNull>>
        - registeredDate: String
        --
        + getName(): String
        + setName(name: String): void
        + getEmail(): String
        + setEmail(email: String): void
        + getAddress(): String
        + setAddress(address: String): void
        + getDateOfBirth(): String
        + setDateOfBirth(dateOfBirth: String): void
        + getRegisteredDate(): String
        + setRegisteredDate(registeredDate: String): void
    }
    
    class PatientResponseDto {
        - id: String
        - name: String
        - email: String
        - address: String
        - dateOfBirth: String
        --
        + getId(): String
        + setId(id: String): void
        + getName(): String
        + setName(name: String): void
        + getEmail(): String
        + setEmail(email: String): void
        + getAddress(): String
        + setAddress(address: String): void
        + getDateOfBirth(): String
        + setDateOfBirth(dateOfBirth: String): void
    }
}

package "com.pm.patientservice.mapper" {
    
    class PatientMapper {
        + {static} toDto(patient: Patient): PatientResponseDto
        + {static} toModel(patientRequestDto: PatientRequestDto): Patient
    }
}

package "com.pm.patientservice.exception" {
    
    class GlobalExceptionHandler <<@ControllerAdvice>> {
        - logger: Logger
        --
        + handleValidationException(ex: MethodArgumentNotValidException): ResponseEntity<Map<String, String>>
        + handleEmailAlreadyExistsException(ex: EmailAlreadyExistsException): ResponseEntity<Map<String, String>>
        + handlePatientNotFoundException(ex: PatientNotFoundException): ResponseEntity<Map<String, String>>
    }
    
    class EmailAlreadyExistsException {
        + EmailAlreadyExistsException(message: String)
    }
    
    class PatientNotFoundException {
        + PatientNotFoundException(message: String)
    }
}

package "com.pm.patientservice.grpc" {
    
    class BillingServiceGrpcClient <<@Service>> {
        - {static} log: Logger
        - blockingStub: BillingServiceBlockingStub
        --
        + BillingServiceGrpcClient(address: String, port: int)
        + createBillingAccount(patientId: String, name: String, email: String): BillingResponse
    }
}

package "com.pm.patientservice.kafka" {
    
    class KafkaProducer <<@Service>> {
        - {static} log: Logger
        - kafkaTemplate: KafkaTemplate<String, byte[]>
        --
        + KafkaProducer(kafkaTemplate: KafkaTemplate<String, byte[]>)
        + sendEvent(patient: Patient): void
    }
}

' Relationships
PatientController --> PatientService : uses
PatientService --> PatientRepository : uses
PatientService --> BillingServiceGrpcClient : uses
PatientService --> KafkaProducer : uses
PatientService --> PatientMapper : uses
PatientRepository --|> JpaRepository
PatientRepository --> Patient : manages
PatientMapper --> Patient : converts
PatientMapper --> PatientRequestDto : converts from
PatientMapper --> PatientResponseDto : converts to
EmailAlreadyExistsException --|> RuntimeException
PatientNotFoundException --|> RuntimeException
GlobalExceptionHandler ..> EmailAlreadyExistsException : handles
GlobalExceptionHandler ..> PatientNotFoundException : handles
KafkaProducer --> Patient : uses

@enduml
```

---

## 4. Billing Service - Class Diagram

```plantuml
@startuml Billing_Service_Class_Diagram
!theme plain
skinparam classAttributeIconSize 0

title Billing Service - Class Diagram

package "com.pm.billingservice" {
    
    class BillingServiceApplication <<@SpringBootApplication>> {
        + {static} main(String[] args): void
    }
}

package "com.pm.billingservice.grpc" {
    
    class BillingGrpcService <<@GrpcService>> {
        - {static} log: Logger
        --
        + createBillingAccount(billingRequest: BillingRequest, responseObserver: StreamObserver<BillingResponse>): void
    }
    
    abstract class BillingServiceImplBase {
        + createBillingAccount(request: BillingRequest, responseObserver: StreamObserver<BillingResponse>): void
    }
}

package "billing (Generated gRPC)" <<generated>> {
    
    class BillingRequest <<protobuf>> {
        - patientId: String
        - name: String
        - email: String
        --
        + getPatientId(): String
        + getName(): String
        + getEmail(): String
        + {static} newBuilder(): Builder
    }
    
    class BillingResponse <<protobuf>> {
        - accountId: String
        - status: String
        --
        + getAccountId(): String
        + getStatus(): String
        + {static} newBuilder(): Builder
    }
    
    class BillingServiceGrpc {
        + {static} newBlockingStub(channel: Channel): BillingServiceBlockingStub
        + {static} newStub(channel: Channel): BillingServiceStub
    }
    
    class BillingServiceBlockingStub {
        + createBillingAccount(request: BillingRequest): BillingResponse
    }
}

' Relationships
BillingGrpcService --|> BillingServiceImplBase
BillingGrpcService ..> BillingRequest : receives
BillingGrpcService ..> BillingResponse : returns
BillingServiceImplBase --> BillingServiceGrpc : generated from

@enduml
```

---

## 5. Analytics Service - Class Diagram

```plantuml
@startuml Analytics_Service_Class_Diagram
!theme plain
skinparam classAttributeIconSize 0

title Analytics Service - Class Diagram

package "com.pm.analyticsservice" {
    
    class AnalyticsServiceApplication <<@SpringBootApplication>> {
        + {static} main(String[] args): void
    }
}

package "com.pm.analyticsservice.kafka" {
    
    class KafkaConsumer <<@Service>> {
        - {static} log: Logger
        --
        + consumeEvent(event: byte[]): void
    }
}

package "patient.events (Generated Protobuf)" <<generated>> {
    
    class PatientEvent <<protobuf>> {
        - id: String
        - name: String
        - email: String
        - eventType: String
        --
        + getId(): String
        + getName(): String
        + getEmail(): String
        + getEventType(): String
        + {static} parseFrom(data: byte[]): PatientEvent
        + {static} newBuilder(): Builder
        + toByteArray(): byte[]
    }
}

' Relationships
AnalyticsServiceApplication --> KafkaConsumer : bootstraps
KafkaConsumer --> PatientEvent : deserializes

@enduml
```

---

## 6. API Gateway - Class Diagram

```plantuml
@startuml API_Gateway_Class_Diagram
!theme plain
skinparam classAttributeIconSize 0

title API Gateway - Class Diagram

package "com.pm.apigateway" {
    
    class ApiGatewayApplication <<@SpringBootApplication>> {
        + {static} main(String[] args): void
    }
}

package "Spring Cloud Gateway" <<Framework>> {
    
    class RouteLocator <<Bean>> {
        + routes: List<Route>
    }
    
    class Route {
        - id: String
        - uri: URI
        - predicates: List<Predicate>
        - filters: List<Filter>
    }
    
    class Predicate {
        + test(exchange: ServerWebExchange): boolean
    }
    
    class GatewayFilter {
        + filter(exchange: ServerWebExchange, chain: GatewayFilterChain): Mono<Void>
    }
}

note right of RouteLocator
  Routes configured in application.yml:
  
  1. patient-service-route
     Path: /api/patients/**
     URI: http://patient-service:4000
     Filter: StripPrefix=1
  
  2. api-docs-patient-route
     Path: /api-docs/patients
     URI: http://patient-service:4000
     Filter: RewritePath
end note

ApiGatewayApplication --> RouteLocator : configures
RouteLocator --> Route : contains
Route --> Predicate : uses
Route --> GatewayFilter : applies

@enduml
```

---

## 7. Entity Relationship Diagram

```plantuml
@startuml Entity_Relationship_Diagram
!theme plain
skinparam linetype ortho

title Patient Management System - Entity Relationship Diagram

entity "Patient" as patient {
    * id : UUID <<PK, AUTO>>
    --
    * name : VARCHAR(255) <<NOT NULL>>
    * email : VARCHAR(255) <<NOT NULL, UNIQUE>>
    * address : VARCHAR(255) <<NOT NULL>>
    * date_of_birth : DATE <<NOT NULL>>
    * registered_date : DATE <<NOT NULL>>
}

entity "BillingAccount" as billing #LightGray {
    * account_id : VARCHAR <<PK>>
    --
    * patient_id : UUID <<FK>>
    * name : VARCHAR
    * email : VARCHAR
    * status : VARCHAR
}

note right of billing
  This entity exists conceptually
  in Billing Service (not persisted
  in current implementation)
end note

entity "PatientEvent" as event #LightBlue {
    * id : VARCHAR <<PK>>
    --
    * name : VARCHAR
    * email : VARCHAR
    * event_type : VARCHAR
}

note right of event
  Protobuf message sent
  via Kafka topic
end note

patient ||--o| billing : "creates"
patient ||--o| event : "publishes"

@enduml
```

---

## 8. Sequence Diagrams

### 8.1 Create Patient Flow

```plantuml
@startuml Sequence_Create_Patient
!theme plain

title Sequence Diagram - Create Patient

actor Client
participant "API Gateway\n:4004" as Gateway
participant "PatientController\n/patients" as Controller
participant "PatientService" as Service
participant "PatientRepository" as Repository
database "Database" as DB
participant "BillingServiceGrpcClient" as GrpcClient
participant "BillingGrpcService\n:9001" as BillingService
participant "KafkaProducer" as Producer
queue "Kafka\npatient-event" as Kafka
participant "KafkaConsumer" as Consumer

Client -> Gateway : POST /api/patients\n{PatientRequestDto}
Gateway -> Controller : POST /patients\n{PatientRequestDto}
activate Controller

Controller -> Service : createPatient(patientRequestDto)
activate Service

Service -> Repository : existsByEmail(email)
Repository -> DB : SELECT COUNT(*) WHERE email = ?
DB --> Repository : count
Repository --> Service : false

Service -> Service : setRegisteredDate(LocalDate.now())
Service -> Service : PatientMapper.toModel(dto)
Service -> Repository : save(patient)
Repository -> DB : INSERT INTO patient
DB --> Repository : patient
Repository --> Service : savedPatient

Service -> GrpcClient : createBillingAccount(id, name, email)
activate GrpcClient
GrpcClient -> BillingService : gRPC: CreateBillingAccount(BillingRequest)
activate BillingService
BillingService -> BillingService : Process billing logic
BillingService --> GrpcClient : BillingResponse{accountId, status}
deactivate BillingService
GrpcClient --> Service : BillingResponse
deactivate GrpcClient

Service -> Producer : sendEvent(patient)
activate Producer
Producer -> Producer : Build PatientEvent protobuf
Producer -> Kafka : send("patient-event", event.toByteArray())
Kafka --> Producer : ack
Producer --> Service : void
deactivate Producer

Kafka -> Consumer : consumeEvent(byte[])
activate Consumer
Consumer -> Consumer : PatientEvent.parseFrom(event)
Consumer -> Consumer : Log analytics data
deactivate Consumer

Service -> Service : PatientMapper.toDto(patient)
Service --> Controller : PatientResponseDto
deactivate Service

Controller --> Gateway : ResponseEntity<PatientResponseDto>
deactivate Controller
Gateway --> Client : 200 OK\n{PatientResponseDto}

@enduml
```

### 8.2 Get All Patients Flow

```plantuml
@startuml Sequence_Get_Patients
!theme plain

title Sequence Diagram - Get All Patients

actor Client
participant "API Gateway\n:4004" as Gateway
participant "PatientController" as Controller
participant "PatientService" as Service
participant "PatientRepository" as Repository
participant "PatientMapper" as Mapper
database "Database" as DB

Client -> Gateway : GET /api/patients
Gateway -> Controller : GET /patients
activate Controller

Controller -> Service : getPatients()
activate Service

Service -> Repository : findAll()
activate Repository
Repository -> DB : SELECT * FROM patient
DB --> Repository : List<Patient>
Repository --> Service : List<Patient>
deactivate Repository

Service -> Mapper : patients.stream().map(toDto)
Mapper --> Service : List<PatientResponseDto>

Service --> Controller : List<PatientResponseDto>
deactivate Service

Controller --> Gateway : ResponseEntity<List<PatientResponseDto>>
deactivate Controller
Gateway --> Client : 200 OK\n[{PatientResponseDto}, ...]

@enduml
```

### 8.3 Update Patient Flow

```plantuml
@startuml Sequence_Update_Patient
!theme plain

title Sequence Diagram - Update Patient

actor Client
participant "API Gateway" as Gateway
participant "PatientController" as Controller
participant "PatientService" as Service
participant "PatientRepository" as Repository
database "Database" as DB

Client -> Gateway : PUT /api/patients/{id}\n{PatientRequestDto}
Gateway -> Controller : PUT /patients/{id}\n{PatientRequestDto}
activate Controller

Controller -> Service : updatePatient(id, patientRequestDto)
activate Service

Service -> Repository : existsByEmail(email)
Repository --> Service : false

Service -> Repository : findById(id)
Repository -> DB : SELECT * FROM patient WHERE id = ?
alt Patient Found
    DB --> Repository : Patient
    Repository --> Service : Optional<Patient>
    
    Service -> Service : Update patient fields
    Service -> Repository : save(patient)
    Repository -> DB : UPDATE patient SET ...
    DB --> Repository : updatedPatient
    Repository --> Service : updatedPatient
    
    Service -> Service : PatientMapper.toDto(patient)
    Service --> Controller : PatientResponseDto
    Controller --> Gateway : 200 OK
    Gateway --> Client : {PatientResponseDto}
else Patient Not Found
    DB --> Repository : null
    Repository --> Service : Optional.empty()
    Service -> Service : throw PatientNotFoundException
    Service --> Controller : PatientNotFoundException
    Controller --> Gateway : 400 Bad Request
    Gateway --> Client : {"message": "Patient not found"}
end

deactivate Service
deactivate Controller

@enduml
```

### 8.4 Delete Patient Flow

```plantuml
@startuml Sequence_Delete_Patient
!theme plain

title Sequence Diagram - Delete Patient

actor Client
participant "API Gateway" as Gateway
participant "PatientController" as Controller
participant "PatientService" as Service
participant "PatientRepository" as Repository
database "Database" as DB

Client -> Gateway : DELETE /api/patients/{id}
Gateway -> Controller : DELETE /patients/{id}
activate Controller

Controller -> Service : deletePatient(id)
activate Service

Service -> Repository : deleteById(id)
activate Repository
Repository -> DB : DELETE FROM patient WHERE id = ?
DB --> Repository : void
Repository --> Service : void
deactivate Repository

Service --> Controller : void
deactivate Service

Controller --> Gateway : 204 No Content
deactivate Controller
Gateway --> Client : 204 No Content

@enduml
```

---

## 9. gRPC Communication Diagram

```plantuml
@startuml gRPC_Communication
!theme plain

title gRPC Communication - Billing Service Integration

package "Patient Service" {
    class BillingServiceGrpcClient <<@Service>> {
        - blockingStub: BillingServiceBlockingStub
        + createBillingAccount(patientId, name, email): BillingResponse
    }
    
    component "ManagedChannel" as channel
}

package "gRPC Protocol" {
    interface "BillingService.proto" as proto {
        + CreateBillingAccount(BillingRequest): BillingResponse
    }
    
    class BillingRequest <<message>> {
        + patientId: string
        + name: string
        + email: string
    }
    
    class BillingResponse <<message>> {
        + accountId: string
        + status: string
    }
}

package "Billing Service" {
    class BillingGrpcService <<@GrpcService>> {
        + createBillingAccount(request, responseObserver): void
    }
    
    component "gRPC Server\n:9001" as server
}

BillingServiceGrpcClient --> channel : creates
channel --> proto : uses
proto --> server : connects to
server --> BillingGrpcService : dispatches
BillingGrpcService ..> BillingRequest : receives
BillingGrpcService ..> BillingResponse : returns

note bottom of channel
  ManagedChannel configured with:
  - address: ${billing.service.address}
  - port: ${billing.service.port:9001}
  - usePlaintext()
end note

@enduml
```

---

## 10. Kafka Event Flow Diagram

```plantuml
@startuml Kafka_Event_Flow
!theme plain

title Kafka Event Flow - Patient Events

package "Patient Service" {
    class PatientService <<@Service>> {
        + createPatient(): PatientResponseDto
    }
    
    class KafkaProducer <<@Service>> {
        - kafkaTemplate: KafkaTemplate<String, byte[]>
        + sendEvent(patient: Patient): void
    }
}

package "Kafka Message" {
    class PatientEvent <<protobuf>> {
        + id: string
        + name: string
        + email: string
        + event_type: string = "PATIENT_CREATED"
    }
}

queue "Apache Kafka" as kafka {
    collections "patient-event\ntopic" as topic
}

package "Analytics Service" {
    class KafkaConsumer <<@Service>> {
        + consumeEvent(event: byte[]): void
    }
}

PatientService --> KafkaProducer : sendEvent(patient)
KafkaProducer --> PatientEvent : builds
PatientEvent --> topic : toByteArray()
topic --> KafkaConsumer : consume\n(groupId: analytics-service)
KafkaConsumer --> PatientEvent : PatientEvent.parseFrom(bytes)

note right of topic
  Topic: patient-event
  Key Serializer: StringSerializer
  Value Serializer: ByteArraySerializer
  Consumer Group: analytics-service
  Auto Offset Reset: earliest
end note

@enduml
```

---

## 11. Package Diagram

```plantuml
@startuml Package_Diagram
!theme plain

title Patient Management System - Package Structure

package "com.pm.apigateway" as apigateway {
    [ApiGatewayApplication]
}

package "com.pm.patientservice" as patientservice {
    package "controller" {
        [PatientController]
    }
    package "service" {
        [PatientService]
    }
    package "repository" {
        [PatientRepository]
    }
    package "Model" {
        [Patient]
    }
    package "dto" {
        [PatientRequestDto]
        [PatientResponseDto]
    }
    package "mapper" {
        [PatientMapper]
    }
    package "exception" {
        [GlobalExceptionHandler]
        [EmailAlreadyExistsException]
        [PatientNotFoundException]
    }
    package "grpc" {
        [BillingServiceGrpcClient]
    }
    package "kafka" as ps_kafka {
        [KafkaProducer]
    }
}

package "com.pm.billingservice" as billingservice {
    package "grpc" as bs_grpc {
        [BillingGrpcService]
    }
}

package "com.pm.analyticsservice" as analyticsservice {
    package "kafka" as as_kafka {
        [KafkaConsumer]
    }
}

package "Generated Code" as generated {
    package "billing" {
        [BillingRequest]
        [BillingResponse]
        [BillingServiceGrpc]
    }
    package "patient.events" {
        [PatientEvent]
    }
}

' Dependencies
apigateway ..> patientservice : routes to
patientservice.controller ..> patientservice.service
patientservice.service ..> patientservice.repository
patientservice.service ..> patientservice.grpc
patientservice.service ..> patientservice.ps_kafka
patientservice.service ..> patientservice.mapper
patientservice.repository ..> patientservice.Model
patientservice.mapper ..> patientservice.Model
patientservice.mapper ..> patientservice.dto
patientservice.controller ..> patientservice.dto
patientservice.grpc ..> generated.billing
patientservice.ps_kafka ..> generated.patient.events
billingservice.bs_grpc ..> generated.billing
analyticsservice.as_kafka ..> generated.patient.events

@enduml
```

---

## 12. Deployment Diagram

```plantuml
@startuml Deployment_Diagram
!theme plain

title Patient Management System - Deployment Diagram

node "Docker Environment" {
    
    node "api-gateway" as gw_node <<container>> {
        component "API Gateway\nSpring Cloud Gateway" as gw
        portin "4004" as gw_port
    }
    
    node "patient-service" as ps_node <<container>> {
        component "Patient Service\nSpring Boot" as ps
        portin "4000" as ps_port
    }
    
    node "billing-service" as bs_node <<container>> {
        component "Billing Service\nSpring Boot + gRPC" as bs
        portin "4001" as bs_http_port
        portin "9001" as bs_grpc_port
    }
    
    node "analytics-service" as as_node <<container>> {
        component "Analytics Service\nSpring Boot + Kafka" as as
        portin "4002" as as_port
    }
    
    database "PostgreSQL / H2" as db {
        storage "patient" as patient_table
    }
    
    queue "Apache Kafka" as kafka {
        collections "patient-event" as topic
    }
}

actor "Client" as client

client --> gw_port : HTTP
gw --> ps_port : HTTP\n/api/patients/**
ps --> db : JDBC
ps --> bs_grpc_port : gRPC
ps --> topic : Produce
topic --> as : Consume

note right of gw_node
  Dockerfile: api-gateway/Dockerfile
  Port: 4004
  Role: API Gateway & Load Balancer
end note

note right of ps_node
  Dockerfile: patient-service/Dockerfile
  Port: 4000
  Dependencies: PostgreSQL, Kafka, Billing Service
end note

note right of bs_node
  Dockerfile: billing-service/Dockerfile
  HTTP Port: 4001
  gRPC Port: 9001
end note

note right of as_node
  Dockerfile: analytics-service/Dockerfile
  Port: 4002
  Kafka Consumer Group: analytics-service
end note

@enduml
```

---

## 13. Exception Handling Flow

```plantuml
@startuml Exception_Handling
!theme plain

title Exception Handling Flow

class PatientController <<@RestController>> {
    + createPatient()
    + updatePatient()
}

class PatientService <<@Service>> {
    + createPatient()
    + updatePatient()
}

class GlobalExceptionHandler <<@ControllerAdvice>> {
    + handleValidationException()
    + handleEmailAlreadyExistsException()
    + handlePatientNotFoundException()
}

class EmailAlreadyExistsException <<RuntimeException>> {
    + message: String
}

class PatientNotFoundException <<RuntimeException>> {
    + message: String
}

class MethodArgumentNotValidException <<Spring>> {
    + bindingResult: BindingResult
}

PatientController --> PatientService : calls
PatientService ..> EmailAlreadyExistsException : throws
PatientService ..> PatientNotFoundException : throws
PatientController ..> MethodArgumentNotValidException : throws (validation)

GlobalExceptionHandler ..> EmailAlreadyExistsException : catches
GlobalExceptionHandler ..> PatientNotFoundException : catches
GlobalExceptionHandler ..> MethodArgumentNotValidException : catches

note right of GlobalExceptionHandler
  Returns ResponseEntity with:
  - HTTP 400 Bad Request
  - Map<String, String> with error details
end note

@enduml
```

---

## 14. State Diagram - Patient Lifecycle

```plantuml
@startuml Patient_State_Diagram
!theme plain

title Patient Entity - State Diagram

[*] --> Created : POST /patients
Created --> BillingAccountCreated : gRPC call success
BillingAccountCreated --> EventPublished : Kafka event sent
EventPublished --> Active : Patient available

Active --> Updated : PUT /patients/{id}
Updated --> Active : Update successful

Active --> Deleted : DELETE /patients/{id}
Deleted --> [*]

state Created {
    [*] --> ValidatingEmail
    ValidatingEmail --> SavingToDb : Email unique
    ValidatingEmail --> [*] : Email exists\n(EmailAlreadyExistsException)
    SavingToDb --> [*] : Saved
}

state BillingAccountCreated {
    [*] --> CallingGrpc
    CallingGrpc --> AccountActive : Response received
    AccountActive --> [*]
}

state EventPublished {
    [*] --> BuildingProtobuf
    BuildingProtobuf --> SendingToKafka
    SendingToKafka --> [*] : Event sent
}

@enduml
```

---

## How to Use These Diagrams

1. **Online Rendering**: Copy any PlantUML code block to [PlantUML Online Server](http://www.plantuml.com/plantuml/uml/)

2. **IDE Plugins**: 
   - IntelliJ IDEA: Install "PlantUML Integration" plugin
   - VS Code: Install "PlantUML" extension

3. **Command Line**: 
   ```bash
   java -jar plantuml.jar plantuml-diagrams.md
   ```

4. **Export Formats**: PNG, SVG, PDF, EPS, and more

---

*Generated for Patient Management System Documentation*

