import { SessionFile } from './sessionfile';
import { SessionImportError } from './sessionimporterror';

const TEXT = `[
  {
    "sessionId": "s-1",
    "extra": 1,
    "questions": [
      { "title": "Q1" },
      {
        "title": "Q2",
        "options": [
          "a",
          "b"
        ]
      }
    ]
  }
]`;

describe('SessionFile', () => {

  it('content_is_the_parsed_json', () => {
    expect(SessionFile.parse(TEXT).content).toEqual(JSON.parse(TEXT));
  });

  it.each([
    ['$', 1],
    ['$[0]', 2],
    ['$[0].sessionId', 3],
    ['$[0].extra', 4],
    ['$[0].questions[1]', 7],
    ['$[0].questions[1].options[1]', 11]
  ])('lineOf_%s_is_the_line_at_which_the_element_starts', (location, line) => {
    expect(SessionFile.parse(TEXT).lineOf(location)).toBe(line);
  });

  it('lineOf_an_element_that_does_not_exist_is_the_line_of_the_enclosing_one', () => {
    expect(SessionFile.parse(TEXT).lineOf('$[0].questions[1].text')).toBe(7);
  });

  it('lineOf_counts_windows_line_ends_once', () => {
    expect(SessionFile.parse(TEXT.replace(/\n/g, '\r\n')).lineOf('$[0].extra')).toBe(4);
  });

  it.each([
    ['a_missing_value', '[\n  { "name": }\n]', 2],
    ['a_missing_comma', '[\n  "a"\n  "b"\n]', 3],
    ['a_trailing_comma', '[\n  "a",\n]', 3],
    ['a_comment', '[\n  // comment\n]', 2],
    ['content_after_the_end', '[]\n[]', 2],
    ['an_empty_file', '', 1]
  ])('parse_when_there_is_%s_then_it_fails_with_the_line', (_, text, line) => {
    let caught: unknown;
    try {
      SessionFile.parse(text);
    } catch (error) {
      caught = error;
    }

    expect(caught).toEqual(
      new SessionImportError('invalid', [{ line, location: '$', rule: 'must be valid JSON' }]));
  });
});
