package com.jobradar.jobs;

import java.util.regex.Pattern;

/** Recognises Indian locations, because job feeds write them as "Bengaluru", "Pune, MH" and so on. */
public final class IndiaLocations {
    private static final Pattern PATTERN = Pattern.compile(
            "\\b(india|bengaluru|bangalore|hyderabad|pune|mumbai|navi mumbai|delhi|gurgaon|gurugram|noida|chennai|kolkata"
          + "|ahmedabad|kochi|cochin|jaipur|chandigarh|indore|coimbatore|thiruvananthapuram|trivandrum|nagpur"
          + "|bhubaneswar|mysuru|mysore|vadodara|surat|lucknow|mohali|ghaziabad|faridabad)\\b",
            Pattern.CASE_INSENSITIVE);

    private IndiaLocations() {}

    public static boolean matches(String text) {
        return text != null && PATTERN.matcher(text).find();
    }
}
