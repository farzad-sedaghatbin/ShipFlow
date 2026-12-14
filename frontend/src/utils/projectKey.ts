/** Suggests a project key from a project name: first letters of the words, or the first four. */
export function generateProjectKey(name: string): string {
  const words = name.trim().split(/\s+/);
  const key =
    words.length === 1
      ? words[0].substring(0, 4)
      : words.map((w) => w[0]).join('').substring(0, 6);
  return key.toUpperCase().replace(/[^A-Z0-9]/g, '');
}
