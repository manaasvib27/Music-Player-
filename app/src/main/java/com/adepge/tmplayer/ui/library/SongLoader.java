package com.adepge.tmplayer.ui.library;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.content.Context;
import android.util.Log;

import com.adepge.tmplayer.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The SongLoader class contains the {@link SongLoader#loadSongs(Context)} method
 * to load in song files from the content provider ({@link MediaStore} API)
 *
 * @version 1.0
 * @author Adam George (original), Manasvi (demo songs)
 */
public class SongLoader {

    /**
     * Adds the demo songs bundled inside the app (res/raw), so the app has something to play
     * even when the device has no music files. Remove this call to hide them.
     */
    private static void addDemoSongs(Context context, List<Song> songs) {
        String base = "android.resource://" + context.getPackageName() + "/";
        songs.add(new Song("", "Twinkle Twinkle Little Star", "Demo Artist", Uri.parse(base + R.raw.demo_twinkle)));
        songs.add(new Song("", "Ode to Joy", "Demo Artist", Uri.parse(base + R.raw.demo_ode_to_joy)));
        songs.add(new Song("", "Jingle Bells", "Demo Artist", Uri.parse(base + R.raw.demo_jingle)));
        songs.add(new Song("", "Mary Had a Little Lamb", "Demo Artist", Uri.parse(base + R.raw.demo_mary_lamb)));
    }

    /**
     * Method to query the {@link MediaStore} API and load all songs
     * found on the device in a list
     *
     * @param context
     * @return a list of {@link Song} objects
     */
    public static List<Song> loadSongs(Context context) {
        List<Song> songs = new ArrayList<>();
        addDemoSongs(context, songs);
        ContentResolver contentResolver = context.getContentResolver();
        Uri songUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        Cursor songCursor = contentResolver.query(songUri, null, null, null, null);

        if (songCursor != null && songCursor.moveToFirst()) {
            int songTitle = songCursor.getColumnIndex(MediaStore.Audio.Media.TITLE);
            int songArtist = songCursor.getColumnIndex(MediaStore.Audio.Media.ARTIST);
            int songAlbumId = songCursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID);

            // Construct a Song object for each file returned
            do {
                String currentTitle = songCursor.getString(songTitle);
                String currentArtist = songCursor.getString(songArtist);
                long currentAlbumId = songCursor.getLong(songAlbumId);

                @SuppressLint("Range") long id = songCursor.getLong(songCursor.getColumnIndex(MediaStore.Audio.Media._ID));
                Log.d("SongLoader", "Song ID: " + id);
                Uri contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                Log.d("SongLoader", "Song Uri: " + contentUri);

                // Query the URI for the AlbumArt (Obtaining the real file path has been restricted after Android 10.0)
                String currentAlbumArt = String.valueOf(ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"),currentAlbumId));
                songs.add(new Song(currentAlbumArt, currentTitle, currentArtist, contentUri));
            } while (songCursor.moveToNext());
        }
        // Close songCursor when reaching the end of list
        if (songCursor != null) {
            songCursor.close();
        }
        return songs;
    }
}
