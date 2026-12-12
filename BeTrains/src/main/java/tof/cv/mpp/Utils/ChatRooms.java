package tof.cv.mpp.Utils;

import android.content.Context;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Chat room keys.
 * <p>
 * Messages live in the existing Firebase {@code chat} node and are filtered on
 * {@code train_id}. Train rooms keep using the vehicle id (unchanged), station
 * rooms use {@code "station:<numeric id>"} (e.g. {@code station:008813003}).
 * Older app versions simply show such messages as another room in the global
 * feed, so the scheme is backward compatible.
 */
public final class ChatRooms {

    public static final String STATION_PREFIX = "station:";

    private static Map<String, String> stationNames;

    private ChatRooms() {
    }

    /** "BE.NMBS.008813003" or "008813003" → "station:008813003". */
    public static String stationKey(String stationId) {
        if (stationId == null)
            return null;
        return STATION_PREFIX + stationId.replace("BE.NMBS.", "");
    }

    public static boolean isStation(String key) {
        return key != null && key.startsWith(STATION_PREFIX);
    }

    /** "station:008813003" → "008813003". */
    public static String stationId(String key) {
        return isStation(key) ? key.substring(STATION_PREFIX.length()) : null;
    }

    /** Human label for a room key: station name, or "IC 1531" for a train. */
    public static String displayName(Context context, String key) {
        if (key == null)
            return "";
        if (isStation(key)) {
            String name = stationName(context, stationId(key));
            return name != null ? name : stationId(key);
        }
        return Utils.getTrainId(key).replaceFirst("^([A-Za-z]+)(\\d)", "$1 $2");
    }

    /** Station name from the bundled iRail station list (FR or NL). */
    public static synchronized String stationName(Context context, String numericId) {
        if (numericId == null || context == null)
            return null;
        if (stationNames == null) {
            stationNames = new HashMap<>();
            String file = Locale.getDefault().getLanguage().equals("nl") ? "stationsnl.json" : "stationsfr.json";
            try (InputStreamReader reader = new InputStreamReader(
                    context.getApplicationContext().getAssets().open(file), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray stations = root.getAsJsonArray("station");
                for (JsonElement e : stations) {
                    JsonObject o = e.getAsJsonObject();
                    String id = o.has("id") ? o.get("id").getAsString().replace("BE.NMBS.", "") : null;
                    String name = o.has("name") ? o.get("name").getAsString()
                            : (o.has("standardname") ? o.get("standardname").getAsString() : null);
                    if (id != null && name != null)
                        stationNames.put(id, name);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return stationNames.get(numericId);
    }
}
