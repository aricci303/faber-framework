package faber.environment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.json.JSONObject;

/**
 * The mission of an agent, as its owners wrote it: prose, always in view as the observed property "mission". The artifact has no operations: an agent reads the properties and cannot change them.
 * Its properties are "version", "mission" and, only if the owners wrote them, "digest" (a short summary) and "change_note" (what changed in this version). A new version replaces the old one atomically.
 */
public final class MissionArtifact extends Artifact {
    public static final String type = "Mission";
    /** The most characters of a mission that can be always in view, and of a digest. */
    public static final int MISSION_LIMIT = 10000, DIGEST_LIMIT = 800;

    /** What the owners wrote: the id, the version (a whole number), the mission, and optionally a digest and a note on the change. */
    public record Text(String id, int version, String mission, String digest, String changeNote) {}

    private static final Set<String> KEYS = Set.of("id", "version", "mission", "digest", "change_note");

    private volatile Text text;

    public MissionArtifact(String id, Workspace workspace, Text text) {
        super(id, type, workspace);
        this.text = text;
        currentObsProperties().put("version", String.valueOf(text.version()));
        currentObsProperties().put("mission", text.mission());
        if (text.digest() != null) currentObsProperties().put("digest", text.digest());
        if (text.changeNote() != null) currentObsProperties().put("change_note", text.changeNote());
    }

    public static MissionArtifact load(String artifactId, Workspace workspace, String resource) { return new MissionArtifact(artifactId, workspace, parse(resource)); }

    public static Text parse(String resource) {
        try (InputStream in = MissionArtifact.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("resource not found: " + resource);
            return parse(new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8)), resource.substring(resource.lastIndexOf('/') + 1));
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    static Text parse(JSONObject j, String file) {
        for (String k : j.keySet()) if (!KEYS.contains(k)) throw new IllegalArgumentException("mission " + file + ": a mission has only id, version, mission and, optionally, digest and change_note; it also has '" + k + "'");
        String id = j.optString("id", "").trim(), mission = j.optString("mission", "");
        if (id.isEmpty()) throw new IllegalArgumentException("mission " + file + ": the mission needs an 'id'");
        if (mission.isBlank()) throw new IllegalArgumentException("mission " + file + ": the mission text is empty");
        if (!j.has("version")) throw new IllegalArgumentException("mission " + file + ": the mission needs a version (a whole number)");
        int version;
        try { version = Integer.parseInt(String.valueOf(j.get("version")).trim()); } catch (NumberFormatException e) { throw new IllegalArgumentException("mission " + file + ": the version must be a whole number, not " + j.get("version")); }
        String digest = j.has("digest") ? j.getString("digest") : null, note = j.has("change_note") ? j.getString("change_note") : null;
        if (mission.length() > MISSION_LIMIT) throw new IllegalArgumentException("mission " + file + ": the mission is " + mission.length() + " characters, and the limit of what is always in view is " + MISSION_LIMIT);
        if (digest != null && digest.length() > DIGEST_LIMIT) throw new IllegalArgumentException("mission " + file + ": the digest is " + digest.length() + " characters, and the limit is " + DIGEST_LIMIT);
        return new Text(id, version, mission, digest, note);
    }

    public Text content() { return text; }

    /** Replaces the mission by a later version that has the same optional properties; the properties change together, and each change is announced to the observers. */
    public void amend(Text next) {
        List<Object[]> updates = new ArrayList<>();
        synchronized (this) {
            if (next.version() <= text.version()) throw new IllegalArgumentException("the new version (" + next.version() + ") must be later than the version in force (" + text.version() + ")");
            if ((next.digest() == null) != (text.digest() == null) || (next.changeNote() == null) != (text.changeNote() == null)) throw new IllegalArgumentException("both versions must have the same optional properties (digest, change_note)");
            synchronized (currentObsProperties()) {
                Object oldVersion = currentObsProperties().get("version"), oldMission = currentObsProperties().get("mission"), oldDigest = currentObsProperties().get("digest"), oldNote = currentObsProperties().get("change_note");
                this.text = next;
                currentObsProperties().put("version", String.valueOf(next.version())); currentObsProperties().put("mission", next.mission());
                updates.add(new Object[] { "version", oldVersion, String.valueOf(next.version()) }); updates.add(new Object[] { "mission", oldMission, next.mission() });
                if (next.digest() != null) { currentObsProperties().put("digest", next.digest()); updates.add(new Object[] { "digest", oldDigest, next.digest() }); }
                if (next.changeNote() != null) { currentObsProperties().put("change_note", next.changeNote()); updates.add(new Object[] { "change_note", oldNote, next.changeNote() }); }
            }
        }
        for (Object[] u : updates) announceObsPropertyChanged((String) u[0], u[1], u[2]);
    }

    @Override
    public synchronized List<Object> doOperation(String op, JSONObject p) {
        throw new IllegalArgumentException("this mission has no operations: its content is in its observed properties (mission, version" + (text.digest() != null ? ", digest" : "") + (text.changeNote() != null ? ", change_note" : "") + ")");
    }

    public static Manual manual(Text text) {
        List<Manual.Param> props = new ArrayList<>(List.of(new Manual.Param("version", "the version of the mission in force"), new Manual.Param("mission", "the mission, in full, as its owners wrote it")));
        if (text.digest() != null) props.add(new Manual.Param("digest", "a short summary of the mission, as its owners wrote it"));
        if (text.changeNote() != null) props.add(new Manual.Param("change_note", "what the owners changed in the version in force, in their own words; it changes when a new version is published"));
        return new Manual(type, "what you are for, as the people who own the job state it. Its content is always in view, in the property mission. You can read it; you cannot change it", null, null, props, List.of(), List.of(), null);
    }
}
