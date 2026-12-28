import { createVNode, render, type VNode } from 'vue'
import AlertDialog from '@/components/ui/alert-dialog/AlertDialog.vue'
import AlertDialogContent from '@/components/ui/alert-dialog/AlertDialogContent.vue'
import AlertDialogHeader from '@/components/ui/alert-dialog/AlertDialogHeader.vue'
import AlertDialogTitle from '@/components/ui/alert-dialog/AlertDialogTitle.vue'
import AlertDialogDescription from '@/components/ui/alert-dialog/AlertDialogDescription.vue'
import AlertDialogFooter from '@/components/ui/alert-dialog/AlertDialogFooter.vue'
import Input from '@/components/ui/input/Input.vue'
import { buttonVariants } from '@/components/ui/button'

interface ConfirmOptions {
  title?: string
  confirmButtonText?: string
  cancelButtonText?: string
}

interface PromptOptions extends ConfirmOptions {
  inputPattern?: RegExp
  inputErrorMessage?: string
}

function mountComponent(component: any, props: Record<string, any>, children?: any) {
  const vnode: VNode = createVNode(component, props, children)
  const container = document.createElement('div')
  document.body.appendChild(container)
  render(vnode, container)

  const destroy = () => {
    render(null, container)
    if (container.parentNode) {
      container.parentNode.removeChild(container)
    }
  }

  return { vnode, destroy, container }
}

export function confirm(message: string, title = '确认', options: ConfirmOptions = {}) {
  return new Promise<void>((resolve, reject) => {
    let isHandled = false
    const handleClose = (action: 'confirm' | 'cancel') => {
      if (isHandled) return
      isHandled = true
      destroy()
      if (action === 'confirm') resolve()
      else reject('cancel')
    }

    const { destroy } = mountComponent(AlertDialog, { 
      open: true, 
      'onUpdate:open': (v: boolean) => {
        if (!v) handleClose('cancel')
      }
    }, {
      default: () => createVNode(AlertDialogContent, null, {
        default: () => [
          createVNode(AlertDialogHeader, null, {
            default: () => [
              createVNode(AlertDialogTitle, null, { default: () => title }),
              createVNode(AlertDialogDescription, null, { default: () => message })
            ]
          }),
          createVNode(AlertDialogFooter, null, {
            default: () => [
              createVNode('button', {
                type: 'button',
                class: buttonVariants({ variant: 'outline' }),
                onClick: () => {
                  handleClose('cancel')
                }
              }, { default: () => options.cancelButtonText || '取消' }),
              createVNode('button', {
                type: 'button',
                class: buttonVariants({ variant: 'default' }),
                onClick: () => {
                  handleClose('confirm')
                }
              }, { default: () => options.confirmButtonText || '确认' })
            ]
          })
        ]
      })
    })
  })
}

export function alert(message: string, title = '提示', options: { confirmButtonText?: string } = {}) {
  return new Promise<void>((resolve) => {
    let isHandled = false
    const handleClose = () => {
      if (isHandled) return
      isHandled = true
      destroy()
      resolve()
    }

    const { destroy } = mountComponent(AlertDialog, { 
      open: true, 
      'onUpdate:open': (v: boolean) => {
        if (!v) handleClose()
      }
    }, {
      default: () => createVNode(AlertDialogContent, null, {
        default: () => [
          createVNode(AlertDialogHeader, null, {
            default: () => [
              createVNode(AlertDialogTitle, null, { default: () => title }),
              createVNode(AlertDialogDescription, null, { default: () => message })
            ]
          }),
          createVNode(AlertDialogFooter, null, {
            default: () => [
              createVNode('button', {
                type: 'button',
                class: buttonVariants({ variant: 'default' }),
                onClick: () => {
                  handleClose()
                }
              }, { default: () => options.confirmButtonText || '知道了' })
            ]
          })
        ]
      })
    })
  })
}

export function prompt(message: string, title = '请输入', options: PromptOptions = {}) {
  return new Promise<string>((resolve, reject) => {
    let inputValue = ''
    let errorMsg = ''
    let isHandled = false

    const handleClose = (action: 'confirm' | 'cancel', value?: string) => {
      if (isHandled) return
      isHandled = true
      destroy()
      if (action === 'confirm') resolve(value || '')
      else reject('cancel')
    }

    const { destroy } = mountComponent(AlertDialog, { 
      open: true, 
      'onUpdate:open': (v: boolean) => {
        if (!v) handleClose('cancel')
      }
    }, {
      default: () => createVNode(AlertDialogContent, null, {
        default: () => [
          createVNode(AlertDialogHeader, null, {
            default: () => [
              createVNode(AlertDialogTitle, null, { default: () => title }),
              createVNode(AlertDialogDescription, null, { default: () => message })
            ]
          }),
          createVNode('div', { class: 'py-4' }, [
            createVNode(Input, { 
              modelValue: inputValue, 
              'onUpdate:modelValue': (val: string) => { inputValue = val },
              onKeyup: (e: KeyboardEvent) => {
                if (e.key === 'Enter') handleClose('confirm', inputValue)
              }
            }),
            errorMsg ? createVNode('p', { class: 'text-sm text-red-500 mt-2' }, errorMsg) : null
          ]),
          createVNode(AlertDialogFooter, null, {
            default: () => [
              createVNode('button', {
                type: 'button',
                class: buttonVariants({ variant: 'outline' }),
                onClick: () => {
                  handleClose('cancel')
                }
              }, { default: () => options.cancelButtonText || '取消' }),
              createVNode('button', {
                type: 'button',
                class: buttonVariants({ variant: 'default' }),
                onClick: () => {
                  if (options.inputPattern && !options.inputPattern.test(inputValue)) {
                    errorMsg = options.inputErrorMessage || '输入不符合要求'
                    return
                  }
                  handleClose('confirm', inputValue)
                }
              }, { default: () => options.confirmButtonText || '确认' })
            ]
          })
        ]
      })
    })
  })
}
