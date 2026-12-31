# Assets

The source file of the app icon, and images for presenting the project
elsewhere. The app never loads these files directly.

## App icon

`icon/shadow-score-icon.svg` is the app icon, at 180 × 180 with rounded corners.
It is exported from the Brilliant canvas `Explorations/AppIcon` in
`design/ShadowScore/`, where it is idea A1 in treatment B1.

The Android app doesn't use this file. Its launcher icon is a set of vector
drawables in `androidApp/src/main/res/`, drawn on the same 180-unit grid. If you
change the icon, export the SVG again and update the paths and colors of the
drawables by hand.

## Social preview images

`social/` has the images that represent the project when someone shares a link
to it:

- `shadow-score-github.png` is the social preview of the GitHub repository, at
  1280 × 640. Upload it under the repository's **Settings > Social preview**.
- `shadow-score-linkedin.png` is the image for a link to the project on
  LinkedIn, at 1200 × 627. Upload it as the thumbnail when you add the link to a
  project on your profile.

The sources are the frames `GitHub social preview` and `LinkedIn link preview`
in the Brilliant canvas `Marketing/SocialPreview` in `design/ShadowScore/`. To
update the images, change both frames, and export each one as a PNG at 1x.
