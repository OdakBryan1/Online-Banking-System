# Online Banking System Documentation

## Project Overview
This is a fully secure online banking system built with Spring Boot. The system provides comprehensive banking functionalities including user management, transactions, loans, savings, and administrative features.

## Technology Stack
- **Framework**: Spring Boot 4.0.3
- **Language**: Java 25
- **Build Tool**: Maven
- **Database**: MySQL
- **Frontend**: Thymeleaf templates with HTML/CSS/JavaScript
- **Security**: Spring Security with BCrypt password encoding
- **ORM**: Spring Data JPA

## Project Structure
```
src/
├── main/
│   ├── java/
│   │   └── com/bank/
│   │       ├── config/           # Security configuration
│   │       ├── controller/       # HTTP controllers (REST and MVC)
│   │       ├── model/            # JPA entities
│   │       ├── repository/       # Data access interfaces
│   │       ├── service/          # Business logic services
│   │       └── security/         # Security configuration
│   └── resources/
│       ├── application.properties # Application configuration
│       ├── static/               # Static assets (CSS, JS)
│       └── templates/            # Thymeleaf HTML templates
└── test/
    └── java/
        └── com/bank/             # Test classes
```

## Key Components

### Controllers
Controllers handle HTTP requests and return appropriate responses (views or data).

**Main Controllers:**
- `AdminController` - Administrative functions
- `AgentController` - Agent-specific operations
- `AirtimeController` - Airtime purchase functionality
- `DashboardController` - Dashboard views for different user types
- `DepositController` - Deposit operations
- `LoanController` - Loan application and management
- `ProfileController` - User profile management
- `SavingsController` - Savings account operations
- `SupportController` - Customer support features
- `TransactionController` - Money transfers and transaction history
- `UserController` - User management
- `WithdrawController` - Withdrawal operations

### Services
Services contain the business logic of the application.

**Main Services:**
- `LoanService` - Loan processing, EMI calculations, repayment scheduling
- `TransactionService` - All financial transactions (transfers, deposits, withdrawals, etc.)
- `UserService` - User registration, authentication, account management
- `CustomUserDetailsService` - Spring Security user details service

### Models
Models represent the database entities using JPA annotations.

**Main Models:**
- `User` - Bank customers and agents
- `Transaction` - Financial transactions between users
- `Loan` - Loan applications and details
- `LoanPayment` - Individual loan repayments
- `Receipt` - Transaction receipts
- `SystemAccount` - Bank's internal accounts
- `TransactionType` - Enum of transaction types

### Repositories
Repositories provide data access layers using Spring Data JPA.

**Main Repositories:**
- `UserRepository` - User data operations
- `TransactionRepository` - Transaction data operations
- `LoanRepository` - Loan data operations
- `LoanPaymentRepository` - Loan payment data operations
- `SystemAccountRepository` - System account data operations
- `ReceiptRepository` - Receipt data operations

## Configuration

### application.properties
```properties
# MySQL Connection
spring.datasource.url=jdbc:mysql://localhost:3306/banking_system?useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
```

### pom.xml Dependencies
- Spring Boot Starter Web
- Spring Boot Starter Data JPA
- Spring Boot Starter Security
- Spring Boot Starter Thymeleaf
- MySQL Connector/J
- Lombok (optional)
- Test dependencies for Spring Boot

## Security
The application uses Spring Security for authentication and authorization:

- **Password Encoding**: BCryptPasswordEncoder
- **User Roles**: 
  - `ROLE_ADMIN` - Full system access
  - `ROLE_AGENT` - Agent-specific operations (deposits, etc.)
  - `ROLE_CUSTOMER` - Regular banking customers
- **Access Control**:
  - Public endpoints: `/`, `/register`, `/login`, `/css/**`, `/js/**`, `/airtime`
  - Admin endpoints: `/admin/**` (requires ADMIN role)
  - All other endpoints require authentication
- **Custom Login Handling**: Redirects users based on role after login
- **CSRF Protection**: Disabled for simplicity (should be enabled in production)

## Database Schema

### Users Table
- `id` (Primary Key)
- `full_name`
- `email` (Unique)
- `pin`
- `savings_balance`
- `phone`
- `role` (CUSTOMER/AGENT)
- `password_hash`
- `account_number` (Unique)
- `balance`
- `national_id` (Unique)
- `status`
- `created_at`
- `savings_lock_until`

### Transactions Table
- `id` (Primary Key)
- `sender_account`
- `receiver_account`
- `type` (ENUM: DEPOSIT, WITHDRAW, TRANSFER, AIRTIME, PAYMENT, BILL, SAVE, RECEIVED, SAVINGS_DEPOSIT, SAVINGS_WITHDRAW, SAVINGS_INTEREST)
- `amount`
- `reference_code`
- `status`
- `user_id` (Foreign Key to Users)
- `agent_id` (Foreign Key to Users)
- `sender_user_id` (Foreign Key to Users)
- `receiver_user_id` (Foreign Key to Users)
- `created_at`
- `commission`
- `profit`

### Loans Table
- `id` (Primary Key)
- `progress`
- `amount`
- `duration_months`
- `interest_rate`
- `status`
- `created_at`
- `penalty_amount`
- `user_id` (Foreign Key to Users)

### Loan Payments Table
- `id` (Primary Key)
- `loan_id` (Foreign Key to Loans)
- `amount`
- `paid_at`

### System Accounts Table
- `id` (Primary Key)
- `account_name` (Unique)
- `balance`

### Receipts Table
- `id` (Primary Key)
- `transaction_id`
- `receipt_number`
- `generated_at`

## Key Features

### User Management
- Registration with unique account number generation
- Email-based authentication
- Role-based access control (Customer/Agent/Admin)
- Account activation/deactivation
- National ID validation

### Financial Transactions
- Money transfers between users
- Deposits and withdrawals
- Airtime purchases
- Savings account management (deposit/withdraw, interest calculation)
- Transaction history and receipts

### Loan System
- Loan application with credit scoring
- Loan approval/rejection by administrators
- Automatic EMI calculation
- Monthly automatic EMI deduction with penalty for late payments
- Loan repayment schedule generation
- Penalty calculation (5% of overdue EMI)

### Agent Functionality
- Agents can perform deposits for customers
- Commission and profit tracking for agents
- Monthly reports for agent performance

### Administrative Features
- User management
- Loan approval/rejection
- System monitoring
- Transaction oversight

### Security Features
- Password hashing with BCrypt
- Session management
- Role-based authorization
- Input validation
- Secure transaction processing

## How to Run the Application

1. **Prerequisites**:
   - JDK 25 or higher
   - Maven 3.6+
   - MySQL Server

2. **Setup**:
   - Create a MySQL database named `banking_system`
   - Update `src/main/resources/application.properties` with your MySQL credentials
   - Ensure MySQL is running on localhost:3306

3. **Build and Run**:
   ```bash
   # Clone the repository
   git clone <repository-url>
   cd onlinebanking
   
   # Build the project
   mvn clean install
   
   # Run the application
   mvn spring-boot:run
   ```
   
   Or run the packaged JAR:
   ```bash
   java -jar target/onlinebanking-0.0.1-SNAPSHOT.jar
   ```

4. **Access the Application**:
   - Open a web browser and navigate to `http://localhost:8080`
   - Register a new user or login with existing credentials
   - Default port is 8080 (can be changed in application.properties)

## API Endpoints (Key)

### Authentication
- `GET /` - Home page
- `GET /login` - Login page
- `GET /register` - Registration page
- `POST /register` - Process registration

### User Operations
- `GET /dashboard/customer` - Customer dashboard
- `GET /dashboard/agent` - Agent dashboard
- `GET /admin/dashboard` - Admin dashboard
- `GET /profile` - User profile
- `POST /profile` - Update profile

### Transactions
- `GET /transfer` - Transfer form
- `POST /transfer/preview` - Transfer preview
- `POST /transfer/confirm` - Confirm transfer
- `GET /transactions` - View transaction history
- `GET /receipts` - View receipts
- `GET /receipt/download/{id}` - Download receipt
- `GET /payments` - Payments page
- `POST /payments/transfer` - Process payment transfer

### Loans
- `GET /loans` - Loan management page
- `POST /loans/apply` - Apply for loan
- `GET /loans/schedule/{loanId}` - View loan repayment schedule

### Savings
- `GET /saving` - Savings account page
- (Handled via UserService methods)

### Airtime
- `GET /airtime` - Airtime purchase page
- (Handled via UserService methods)

### Support
- `GET /support` - Support page
- `GET /customer_support` - Customer support
- `GET /user_support` - User support

### Admin
- `GET /admin/**` - Admin-only endpoints (requires ADMIN role)

### Agent
- `GET /dashboard/agent` - Agent dashboard
- (Specific agent operations handled via services)

## Error Handling
- Custom error pages for common HTTP errors
- Validation feedback in forms
- Transaction failure messages
- Login error messages

## Scheduled Tasks
- **Monthly Interest Application**: Runs on the 1st of every month at midnight to apply interest to savings accounts
- **Monthly Loan EMI Deduction**: Runs on the 1st of every month at midnight to deduct loan EMIs and apply penalties for late payments

## Future Enhancements
- Enable CSRF protection in production
- Add email notifications for transactions
- Implement two-factor authentication
- Add more detailed reporting and analytics
- Implement foreign currency support
- Add mobile-responsive design improvements
- Integrate with payment gateways for real-world transactions
- Add audit logging for all transactions
- Implement transaction limits and fraud detection

## License
This project is developed for educational purposes. Please refer to the LICENSE file for specific licensing information.

---
*Documentation generated as part of the online banking system project.*