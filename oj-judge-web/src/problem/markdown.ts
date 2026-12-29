/**
 * 题面 Markdown 渲染：关闭原始 HTML，代码块走 highlight.js。
 *
 * @author jacobzp
 */
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'

const markdown = new MarkdownIt({
  html: false,
  linkify: true,
  highlight(code, language) {
    if (language && hljs.getLanguage(language)) {
      try {
        return hljs.highlight(code, { language, ignoreIllegals: true }).value
      } catch {
        return ''
      }
    }
    return ''
  },
})

export function renderMarkdown(source: string): string {
  return markdown.render(source || '')
}
