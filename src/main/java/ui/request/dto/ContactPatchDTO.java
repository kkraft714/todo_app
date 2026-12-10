package ui.request.dto;

import server.element.*;
import server.note.Entity.EntityType;

import java.util.List;

public class ContactPatchDTO extends EntityPatchDTO {
    public String firstName;
    public String lastName;
    public List<Address> addresses;
    public List<Phone> phoneNumbers;
    public List<Email> emails;

    public ContactPatchDTO withFirstName(String firstName) { this.firstName = firstName; return this; }
    public ContactPatchDTO withLastName(String lastName) { this.lastName = lastName; return this; }
    public ContactPatchDTO withAddresses(List<Address> addresses) { this.addresses = addresses; return this; }
    public ContactPatchDTO withPhoneNumbers(List<Phone> phoneNumbers) { this.phoneNumbers = phoneNumbers; return this; }
    public ContactPatchDTO withEmails(List<Email> emails) { this.emails = emails; return this; }
}
