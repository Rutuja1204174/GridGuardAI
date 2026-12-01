# GridGuardAI – Smart Grid Cybersecurity System

GridGuardAI is a Java Spring Boot application that monitors simulated smart grid network traffic and detects potential cyber threats using machine learning.

### Features
- Simulates traffic across 20 grid nodes.
- Detects DoS, FDI, and Unauthorized Access attacks using a Weka J48 Decision Tree.
- Generates and manages security alerts.
- Provides a dashboard for monitoring network activity.
- Includes role-based authentication and a Claude AI chatbot.

### Technologies Used
Java 17, Spring Boot, Weka, MySQL, Spring Security, Hibernate, HTML, CSS, JavaScript, Claude API.

### How to Run
1. Clone this repository.
2. Configure MySQL credentials in `application.properties`.
3. Run the application using Maven:
   `mvn spring-boot:run`
4. Open `http://localhost:8080` in your browser.
