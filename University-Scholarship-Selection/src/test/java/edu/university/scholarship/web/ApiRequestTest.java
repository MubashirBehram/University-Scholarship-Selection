package edu.university.scholarship.web;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.Base64;
import java.util.Map;
import org.junit.Test;

// Checks how the REST API reads addresses, JSON bodies, and the sign-in header.
public class ApiRequestTest {
    @Test
    public void readsResourceAndIdFromAddress() {
        assertArrayEquals(new String[] {"students", null}, ApiServlet.parsePath("/students"));
        assertArrayEquals(new String[] {"students", "DEMO-001"}, ApiServlet.parsePath("/students/DEMO-001"));
    }

    @Test
    public void rejectsUnknownAddresses() {
        for (String path : new String[] {null, "/", "/staff", "/students/1/gpa"}) {
            assertNull(ApiServlet.parsePath(path));
        }
    }

    @Test
    public void readsTextAndNumbersFromJson() {
        Map<String, String> fields = ApiServlet.parseFields("{\"full_name\": \"Ali Khan\", \"gpa\": 3.50}");
        assertEquals("Ali Khan", fields.get("full_name"));
        assertEquals("3.50", fields.get("gpa"));
    }

    @Test
    public void rejectsBodiesThatAreNotOneFlatJsonObject() {
        for (String json : new String[] {"", "[]", "{\"gpa\":", "{\"gpa\": null}", "{\"gpa\": [3]}"}) {
            assertThrows(IllegalArgumentException.class, () -> ApiServlet.parseFields(json));
        }
    }

    @Test
    public void readsBasicSignInHeader() {
        String header = "Basic " + Base64.getEncoder().encodeToString("ayesha24:Pass:word1!".getBytes());
        assertArrayEquals(new String[] {"ayesha24", "Pass:word1!"}, ApiAuthFilter.readBasicHeader(header));
    }

    @Test
    public void rejectsMissingOrMalformedSignInHeader() {
        for (String header : new String[] {null, "", "Bearer abc", "Basic ???", "Basic bm9jb2xvbg=="}) {
            assertNull(ApiAuthFilter.readBasicHeader(header));
        }
    }
}
