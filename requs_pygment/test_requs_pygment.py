# SPDX-FileCopyrightText: Copyright (c) 2009-2026 Yegor Bugayenko
# SPDX-License-Identifier: MIT

import unittest

from pygments import highlight, lex
from pygments.formatters import HtmlFormatter
from pygments.token import Error, Keyword, Name, Punctuation, String, Text

try:
    from requs_pygment.requs_pygment import RequsLexer
except ModuleNotFoundError:
    from requs_pygment import RequsLexer


class RequsLexerTest(unittest.TestCase):
    def test_multiline_markdown_block_from_issue_376(self):
        code = 'Vision: """\nA short description.\n""".'
        tokens = list(lex(code, RequsLexer()))
        text_tokens = [value for token_type, value in tokens if token_type == Text and value.strip() != '']
        self.assertEqual(text_tokens, ['"""\nA short description.\n"""'])
        self.assertEqual(
            [value for token_type, value in tokens if token_type == String],
            [],
        )
        self.assertEqual(
            [value for token_type, value in tokens if token_type == Error and '"' in value],
            [],
        )
        self.assertEqual(
            [(token_type, value) for token_type, value in tokens if token_type in (Name, Punctuation)],
            [(Name, 'Vision'), (Punctuation, ':')],
        )

    def test_single_line_triple_quoted_block(self):
        code = 'Fraction is """a math calculator""".'
        tokens = list(lex(code, RequsLexer()))
        self.assertEqual(
            [
                (token_type, value)
                for token_type, value in tokens
                if token_type in (Name, Keyword, Text) and value.strip() != ''
            ],
            [
                (Name, 'Fraction'),
                (Keyword, 'is'),
                (Text, '"""a math calculator"""'),
            ],
        )
        self.assertEqual(
            [value for token_type, value in tokens if token_type == String],
            [],
        )
        self.assertEqual(
            [value for token_type, value in tokens if token_type == Error and '"' in value],
            [],
        )

    def test_markdown_block_with_blank_lines_and_syntax_words(self):
        code = (
            'Vision: """\n'
            '  This is Markdown.\n'
            '\n'
            '  <p>This is also</p>\n'
            '""".'
        )
        text_tokens = [
            value for token_type, value in lex(code, RequsLexer())
            if token_type == Text and value.strip() != ''
        ]
        self.assertEqual(
            text_tokens,
            ['"""\n  This is Markdown.\n\n  <p>This is also</p>\n"""'],
        )

    def test_quotes_inside_markdown_block(self):
        for code in (
            'Vision: """ this is a "test" """.',
            '"""He said "hello" and \'hi\'."""',
            '"""She said ""nested"" quotes."""',
        ):
            tokens = list(lex(code, RequsLexer()))
            text_tokens = [value for token_type, value in tokens if token_type == Text and value.strip() != '']
            self.assertEqual(len(text_tokens), 1)
            self.assertTrue(text_tokens[0].startswith('"""'))
            self.assertTrue(text_tokens[0].endswith('"""'))
            self.assertEqual([value for token_type, value in tokens if token_type == String], [])
            self.assertEqual([value for token_type, value in tokens if token_type == Error and '"' in value], [])

    def test_multiple_markdown_blocks_do_not_merge(self):
        same_line = '"""first""" and """second"""'
        tokens = [
            (token_type, value)
            for token_type, value in lex(same_line, RequsLexer())
            if value.strip() != ''
        ]
        self.assertEqual(
            tokens,
            [
                (Text, '"""first"""'),
                (Keyword, 'and'),
                (Text, '"""second"""'),
            ],
        )

        consecutive = (
            'Vision: """\n'
            'First block.\n'
            '""".\n'
            'Scope: """\n'
            'Second block.\n'
            '""".'
        )
        text_tokens = [
            value for token_type, value in lex(consecutive, RequsLexer())
            if token_type == Text and value.strip() != ''
        ]
        self.assertEqual(
            text_tokens,
            [
                '"""\nFirst block.\n"""',
                '"""\nSecond block.\n"""',
            ],
        )

    def test_ordinary_double_quoted_strings_stay_string(self):
        code = 'System is "a simple calculator app"'
        tokens = [
            (token_type, value)
            for token_type, value in lex(code, RequsLexer())
            if value.strip() != ''
        ]
        self.assertEqual(
            tokens,
            [
                (Name, 'System'),
                (Keyword, 'is'),
                (String, '"a simple calculator app"'),
            ],
        )

        mixed = '"plain string" and """markdown"""'
        mixed_tokens = [
            (token_type, value)
            for token_type, value in lex(mixed, RequsLexer())
            if value.strip() != ''
        ]
        self.assertEqual(
            mixed_tokens,
            [
                (String, '"plain string"'),
                (Keyword, 'and'),
                (Text, '"""markdown"""'),
            ],
        )

    def test_minimal_markdown_blocks_and_grammar_boundaries(self):
        single_space = [
            (token_type, value)
            for token_type, value in lex('""" """', RequsLexer())
            if value.strip() != ''
        ]
        self.assertEqual(single_space, [(Text, '""" """')])

        single_newline = [
            (token_type, value)
            for token_type, value in lex('"""\n"""', RequsLexer())
            if value.strip() != ''
        ]
        self.assertEqual(single_newline, [(Text, '"""\n"""')])

        escaped = r'"""Line with \"quote\" and [link](https://example.com)."""'
        escaped_tokens = [
            (token_type, value)
            for token_type, value in lex(escaped, RequsLexer())
            if value.strip() != ''
        ]
        self.assertEqual(escaped_tokens, [(Text, escaped)])

        empty_tokens = [
            token_type
            for token_type, value in lex('""""""', RequsLexer())
            if value.strip() != ''
        ]
        self.assertNotIn(Text, empty_tokens)

    def test_html_highlight_has_no_error_or_string_spans_for_markdown_block(self):
        code = 'Vision: """\nA short description.\n""".'
        html = highlight(code, RequsLexer(), HtmlFormatter())
        self.assertIn('<span class="n">Vision</span><span class="p">:</span>', html)
        self.assertIn('"""\nA short description.\n"""', html)
        self.assertNotIn('<span class="s">', html)
        self.assertNotIn('<span class="err">"</span>', html)
        self.assertNotIn('<span class="err">&quot;</span>', html)
        self.assertNotIn('<span class="err"> ""</span>', html)


if __name__ == '__main__':
    unittest.main()
