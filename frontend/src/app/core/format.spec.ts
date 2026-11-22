import { money, blankToNull, fullName } from './format';

describe('format helpers', () => {
  it('formats cents as whole dollars', () => {
    expect(money(48000)).toBe('$480');
    expect(money(0)).toBe('$0');
  });

  it('drops blank strings', () => {
    expect(blankToNull('  ')).toBeNull();
    expect(blankToNull(' Ada ')).toBe('Ada');
  });

  it('joins prospect names', () => {
    expect(fullName({ firstName: 'Olivia', lastName: 'Chen' })).toBe('Olivia Chen');
  });
});
