export const byId = (id) => document.getElementById(id);

/** Creates an element. Text from the backend always goes in as text and never as HTML. */
export function element(tag, properties = {}, ...children) {
    const created = Object.assign(document.createElement(tag), properties);
    created.append(...children);
    return created;
}
