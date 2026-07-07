package org.example;

public class ActualUser {
    private static boolean registratedUser = false;
    private static boolean admin = false;

    public static boolean isRegistratedUser() {
        return registratedUser;
    }

    public static void setRegistratedUser(boolean registratedUser) {
        ActualUser.registratedUser = registratedUser;
    }

    public static boolean isAdmin() {
        return admin;
    }

    public static void setAdmin(boolean admin) {
        ActualUser.admin = admin;
    }
}