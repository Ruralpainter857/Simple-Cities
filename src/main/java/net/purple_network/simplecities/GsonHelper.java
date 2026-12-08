package net.purple_network.simplecities;

import com.google.gson.Gson;

public class GsonHelper {
    private static final Gson GSON = new Gson();

    public static Gson getGson(){
        return GSON;
    }


}

