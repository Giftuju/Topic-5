import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import HighlightText from '../src/components/HighlightText.vue'

describe('HighlightText.vue', () => {
  it('wraps matched ranges in <mark> elements', () => {
    const wrapper = mount(HighlightText, {
      props: {
        text: 'Database normalization removes redundancy.',
        highlights: [{ start: 0, end: 8, term: 'database' }, { start: 9, end: 22, term: 'normalization' }]
      }
    })
    const marks = wrapper.findAll('mark')
    expect(marks).toHaveLength(2)
    expect(marks[0].text()).toBe('Database')
    expect(marks[1].text()).toBe('normalization')
    expect(wrapper.text()).toBe('Database normalization removes redundancy.')
  })

  it('renders dangerous HTML as plain text (XSS protection)', () => {
    const attack = '<script>alert("xss")</script><img src=x onerror=alert(1)>'
    const wrapper = mount(HighlightText, {
      props: {
        text: attack,
        highlights: [{ start: 0, end: 8, term: 'script' }]
      }
    })
    expect(wrapper.find('script').exists()).toBe(false)
    expect(wrapper.find('img').exists()).toBe(false)
    expect(wrapper.text()).toBe(attack)
    expect(wrapper.findAll('mark')).toHaveLength(1)
    expect(wrapper.find('mark').text()).toBe('<script>')
  })

  it('renders plain text when no highlights are provided', () => {
    const wrapper = mount(HighlightText, { props: { text: 'plain passage' } })
    expect(wrapper.findAll('mark')).toHaveLength(0)
    expect(wrapper.text()).toBe('plain passage')
  })
})
