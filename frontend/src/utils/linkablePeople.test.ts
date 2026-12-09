import { describe, expect, it } from 'vitest';
import { peopleWithoutAccount } from './linkablePeople';

describe('peopleWithoutAccount', () => {
  it('leaves out people who already have an account and inactive people', () => {
    const people = [
      { id: 1, isActive: true },
      { id: 2, isActive: true },
      { id: 3, isActive: false },
    ];

    expect(peopleWithoutAccount(people, [{ personId: 1 }, { personId: null }])).toEqual([people[1]]);
  });
});
