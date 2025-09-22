package com.bajaj.demo;

import com.bajaj.demo.dto.WebhookResponse;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class AppStartupRunner implements CommandLineRunner {

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public void run(String... args) throws Exception {
        // STEP 1: Generate webhook
        String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

        // 🔹 Replace with your actual details
        String requestBody = "{ \"name\": \"Anushka Sharma\", " +
                "\"regNo\": \"0002AL221013\", " +
                "\"email\": \"anushka4404@gmail.com\" }";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<WebhookResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    WebhookResponse.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                WebhookResponse webhookResponse = response.getBody();
                String webhookUrl = webhookResponse.getWebhook();
                String accessToken = webhookResponse.getAccessToken();

                System.out.println("✅ Webhook URL received: " + webhookUrl);
                System.out.println("✅ Access Token received: " + accessToken);

                // STEP 2: Solve SQL Problem
                String finalQuery = solveSQLProblem("REG12347"); // 🔹 pass your regNo here

                // STEP 3: Submit solution
                submitSolution(webhookUrl, accessToken, finalQuery);

            } else {
                System.out.println("❌ Failed to generate webhook. Status: " + response.getStatusCode());
            }
        } catch (Exception e) {
            System.out.println("❌ Exception while calling webhook API: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Solves SQL based on last two digits of regNo
     * Odd → Question 1
     * Even → Question 2 (placeholder)
     */
    private String solveSQLProblem(String regNo) {
        // Extract last two digits safely
        String digitsOnly = regNo.replaceAll("\\D", "");
        if (digitsOnly.length() < 2) {
            throw new IllegalArgumentException("RegNo does not have enough digits");
        }
        int lastTwo = Integer.parseInt(digitsOnly.substring(digitsOnly.length() - 2));

        if (lastTwo % 2 == 1) {
            // Odd → Question 1 (highest salary not on 1st of month)
            return "SELECT \n" +
                   "    p.AMOUNT AS SALARY,\n" +
                   "    CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,\n" +
                   "    TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,\n" +
                   "    d.DEPARTMENT_NAME\n" +
                   "FROM PAYMENTS p\n" +
                   "JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID\n" +
                   "JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID\n" +
                   "WHERE p.AMOUNT = (\n" +
                   "    SELECT MAX(AMOUNT)\n" +
                   "    FROM PAYMENTS\n" +
                   "    WHERE DAY(PAYMENT_TIME) <> 1\n" +
                   ")\n" +
                   "AND DAY(p.PAYMENT_TIME) <> 1;";
        } else {
            // Even → Question 2 (replace with actual SQL when available)
            return "SELECT ... FROM ... WHERE ...;";
        }
    }

    /**
     * Sends your SQL solution to webhook URL with JWT authorization
     */
    private void submitSolution(String webhookUrl, String accessToken, String query) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // JWT token in Authorization header
        headers.set("Authorization", accessToken);

        String requestBody = "{ \"finalQuery\": \"" + query.replace("\"", "\\\"") + "\" }";

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    webhookUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                System.out.println("✅ Successfully submitted solution!");
                System.out.println("Server response: " + response.getBody());
            } else {
                System.out.println("❌ Submission failed. Status: " + response.getStatusCode());
                System.out.println("Response: " + response.getBody());
            }
        } catch (Exception e) {
            System.out.println("❌ Exception while submitting solution: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
