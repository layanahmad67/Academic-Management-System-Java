package academic.model;


public class Admin extends User {

    public Admin() {
        super();
    }

    public Admin(int userId, String username, String password, String fullName, String email) {
        super(userId, username, password, fullName, "ADMIN", email);
    }

    public Admin(String username, String password, String fullName, String email) {
        super(username, password, fullName, "ADMIN", email);
    }

    @Override
    public String toString() {
        return "Admin{" +
                "userId=" + getUserId() +
                ", username='" + getUsername() + '\'' +
                ", fullName='" + getFullName() + '\'' +
                ", email='" + getEmail() + '\'' +
                '}';
    }
}
