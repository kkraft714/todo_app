package server.note;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.DiscriminatorValue;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Objects;

/**
 * Represents a web link.
 */
// ToDo: Support entering a link as free text and storing and displaying it as a URL
@jakarta.persistence.Entity
@DiscriminatorValue("LINK")
public class Link extends NoteBase {
  // ToDo: Define this as a URI instead of URL?
  @JsonProperty("url")
  private URL linkURL;
  private boolean broken = false;   // True if the link is inaccessible/broken

  public Link(String linkName, String linkNote, String url) {
    super(linkName, linkNote);
    setUrl(url);
  }

  public Link(String name, String url) { this(name, null, url); }

  protected Link() {}   // No-arg constructor required by Hibernate

  public URL getUrl() { return linkURL; }
  public void setUrl(String linkURL) {
    try {
      this.linkURL = new URI(linkURL).toURL();
    } catch (URISyntaxException|MalformedURLException ex) {
      throw new RuntimeException("Failed to create link for URL: " + linkURL, ex);
    }
  }
  @JsonIgnore
  public String getURLString() { return linkURL != null ? linkURL.toString() : null; }

  // ToDo: Add testLink() and set broken = true if it can't be accessed?
  public boolean isBroken() { return broken; }
  public void setBroken(boolean value) { broken = value; }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Link l)) return false;
    return Objects.equals(name, l.getName()) && Objects.equals(description, l.getDescription())
            && Objects.equals(linkURL, l.getUrl()) && Objects.equals(broken, l.isBroken());
  }

  @Override
  public int hashCode() { return Objects.hash(name, description, linkURL, broken); }

  @Override
  public String toString() {
    return "Link:\n" + super.toString() + "\n" + linkURL.toString();
  }
}
