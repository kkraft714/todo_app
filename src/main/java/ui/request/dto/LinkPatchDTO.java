package ui.request.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class LinkPatchDTO extends NoteBasePatchDTO<LinkPatchDTO> {
    @JsonProperty("url")
    public String url;
    public Boolean broken;

    public LinkPatchDTO withUrl(String url) { this.url = url; return self(); }
    public LinkPatchDTO withBroken(Boolean broken) { this.broken = broken; return self(); }
}
