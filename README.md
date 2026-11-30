# Subway Gymers 🏃🚆

**Your body is the controller.** A Subway Surfers-style cardio game that runs in the browser — built after a viral "Immersive Workout" reel: a kids' game did *this* to you? 😭

## Play
**Live:** https://manojstars.github.io/subway-gymers/

1. Open the page (phone, laptop, or cast it to your TV).
2. **Play with Camera** — prop the device a few steps back so your whole body is in frame. Tracking runs 100% on your device (MediaPipe Pose) — no video is recorded or sent anywhere.
3. Or **Play with Keyboard** if you just want to test it.

## Moves
| Move | Body | Keyboard | Use it for |
|---|---|---|---|
| Change lane | Lean left / right | ← → | Dodge trains 🚆 |
| Jump | Jump | ↑ / Space | Barriers 🚧 |
| Duck | Squat / duck | ↓ | Overhead signs ⛔ |
| Run | Run in place | R (tap) | Steps + calories counter |

Score = distance + coins. Speed rises the longer you survive. HUD tracks score, coins, distance, steps, estimated calories and time.

## Tech
Single `index.html` — Canvas 2D game, MediaPipe Pose (CDN) for body tracking, WebAudio bleeps (no audio files). No build step, no backend. Hosted on GitHub Pages.

## Privacy
Camera frames are processed locally in your browser by the pose model. Nothing is uploaded, recorded or stored.
