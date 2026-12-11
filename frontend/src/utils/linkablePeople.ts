/** People who can still be given an account: active, and not linked to one already. */
export function peopleWithoutAccount<T extends { id: number; isActive?: boolean }>(
  people: T[],
  users: { personId?: number | null }[],
): T[] {
  const linked = new Set(users.map((u) => u.personId));
  return people.filter((p) => p.isActive && !linked.has(p.id));
}
