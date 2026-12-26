/**
 * Parts of the interface whose backend does not exist yet. A setting is read when the app is
 * built; without it the part stays hidden.
 */
export const features = {
  /** Uploads and the library, served by content-service. */
  files: process.env.NEXT_PUBLIC_FEATURE_FILES === "true",
};
