/**
 * 表单验证规则
 */

/**
 * 验证用户名
 */
export const validateUsername = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入用户名'))
  } else if (value.length < 3 || value.length > 20) {
    callback(new Error('用户名长度在3到20个字符之间'))
  } else {
    callback()
  }
}

/**
 * 验证密码
 */
export const validatePassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入密码'))
  } else if (value.length < 6) {
    callback(new Error('密码长度不能少于6个字符'))
  } else {
    callback()
  }
}

/**
 * 验证手机号
 */
export const validatePhone = (rule, value, callback) => {
  if (!value) {
    callback()
  } else {
    const reg = /^1[3-9]\d{9}$/
    if (!reg.test(value)) {
      callback(new Error('请输入正确的手机号'))
    } else {
      callback()
    }
  }
}

/**
 * 验证邮箱
 */
export const validateEmail = (rule, value, callback) => {
  if (!value) {
    callback()
  } else {
    const reg = /^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/
    if (!reg.test(value)) {
      callback(new Error('请输入正确的邮箱'))
    } else {
      callback()
    }
  }
}

/**
 * 验证身份证号
 */
export const validateIdCard = (rule, value, callback) => {
  if (!value) {
    callback()
  } else {
    const reg = /(^\d{15}$)|(^\d{18}$)|(^\d{17}(\d|X|x)$)/
    if (!reg.test(value)) {
      callback(new Error('请输入正确的身份证号'))
    } else {
      callback()
    }
  }
}
