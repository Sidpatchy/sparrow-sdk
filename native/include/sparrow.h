/* SPDX-License-Identifier: LGPL-3.0-only */
#ifndef SPARROW_NATIVE_H
#define SPARROW_NATIVE_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

/* Blocking worker-thread API. Strings are UTF-8. A NULL username selects API
 * key authentication. The handle owns the connection and copies all inputs.
 * Call cancel from another thread on shutdown, then join users before close. */
typedef struct sparrow_client sparrow_client;
sparrow_client *sparrow_open(const char *server, const char *username, const char *secret,
                             int allow_insecure_lan);
void sparrow_cancel(sparrow_client *);
void sparrow_close(sparrow_client *);

enum { SPARROW_UNAVAILABLE = -1, SPARROW_DENIED = -2, SPARROW_INVALID = -3,
       SPARROW_CANCELLED = -4 };
enum { SPARROW_TRANSCODE_DOWNLOAD = 1, SPARROW_TASTE = 2, SPARROW_RADIO = 4,
       SPARROW_SEEK = 8 };
/* Negative error or nonnegative capability mask. */
int sparrow_probe(sparrow_client *);

/* Visitors execute synchronously. Copy strings before returning and never
 * unwind through the C boundary. List functions return a count or an error. */
typedef void (*sparrow_track_fn)(void *context, const char *id, const char *title,
                                 const char *artist, const char *album, const char *album_id,
                                 const char *cover, int seconds, int disc, int number);
typedef void (*sparrow_playlist_fn)(void *context, const char *id, const char *name);
int sparrow_tracks(sparrow_client *, int offset, int count, sparrow_track_fn, void *);
int sparrow_playlists(sparrow_client *, sparrow_playlist_fn, void *);
int sparrow_playlist(sparrow_client *, const char *id, sparrow_track_fn, void *);
int sparrow_radio(sparrow_client *, const char *request_id, sparrow_track_fn, void *);

/* Authenticated URLs are credentials. Never log, persist, or follow redirects.
 * Free the result with sparrow_free. NULL indicates failure. For downloads,
 * kbps=0 selects original. Request Opus downloads only after discovery. */
enum { SPARROW_STREAM = 0, SPARROW_DOWNLOAD = 1, SPARROW_COVER = 2 };
char *sparrow_url(sparrow_client *, int kind, const char *id, int kbps, int offset_seconds);
void sparrow_free(char *value);

/* Returns zero on success. Retry with identical IDs and timestamps. */
int sparrow_report(sparrow_client *, const char *event_id, const char *track_id,
                   int64_t listened_ms, int64_t duration_ms, int64_t occurred_at,
                   const char *action, const char *source, const char *session_id);
int sparrow_scrobble(sparrow_client *, const char *track_id, int64_t occurred_at);

#ifdef __cplusplus
}
#endif
#endif
