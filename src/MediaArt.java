package io.github.bnt001.driveplayermobile;

import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.os.ParcelFileDescriptor;

final class MediaArt {
  String artist, album;
  Bitmap image;

  static MediaArt read(ParcelFileDescriptor file, long offset, long length) {
    MediaArt data = new MediaArt();
    try (MediaMetadataRetriever r = new MediaMetadataRetriever()) {
      if (length < 0) r.setDataSource(file.getFileDescriptor());
      else r.setDataSource(file.getFileDescriptor(), offset, length);
      data.artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
      data.album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);
      byte[] raw = r.getEmbeddedPicture();
      if (raw == null || raw.length > 4194304) return data;
      BitmapFactory.Options opt = new BitmapFactory.Options();
      opt.inJustDecodeBounds = true;
      BitmapFactory.decodeByteArray(raw, 0, raw.length, opt);
      int edge = Math.max(opt.outWidth, opt.outHeight);
      if (edge <= 0 || edge > 16000) return data;
      opt.inSampleSize = 1;
      while (edge / opt.inSampleSize > 512) opt.inSampleSize *= 2;
      opt.inJustDecodeBounds = false;
      Bitmap decoded = BitmapFactory.decodeByteArray(raw, 0, raw.length, opt);
      if (decoded != null) {
        int w = decoded.getWidth(), h = decoded.getHeight(), s = Math.min(w, h);
        data.image = Bitmap.createBitmap(decoded, (w - s) / 2, (h - s) / 2, s, s);
      }
    } catch (Exception ignored) {
    }
    return data;
  }

  static Bitmap fallback(Context c, String id) {
    Bitmap cover = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
    Playing.Cover v = new Playing.Cover(c);
    v.key = id;
    v.layout(0, 0, 320, 320);
    v.draw(new Canvas(cover));
    return cover;
  }
}
