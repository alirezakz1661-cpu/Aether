use jni::objects::{JClass, JString};
use jni::sys::{jlong, jstring};
use jni::JNIEnv;
use std::ffi::{CStr, CString};
use std::os::raw::c_char;

fn input_string(env: &mut JNIEnv, value: JString) -> String {
    env.get_string(&value).map(|s| s.into()).unwrap_or_default()
}

fn output_string(env: &mut JNIEnv, value: String) -> jstring {
    env.new_string(value)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn take_reply(raw: *mut c_char) -> String {
    if raw.is_null() {
        return r#"{"ok":false,"error":"null native reply"}"#.to_string();
    }

    let result = unsafe { CStr::from_ptr(raw) }
        .to_string_lossy()
        .into_owned();

    unsafe {
        crate::ffi::aether_string_free(raw);
    }

    result
}

fn make_c_string(value: String) -> Result<CString, String> {
    CString::new(value).map_err(|_| "input contains a null byte".to_string())
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_version(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    output_string(&mut env, take_reply(crate::ffi::aether_version()))
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_identityOpen(
    mut env: JNIEnv,
    _class: JClass,
    payload: JString,
) -> jstring {
    let result = make_c_string(input_string(&mut env, payload))
        .map(|value| unsafe { take_reply(crate::ffi::aether_identity_open(value.as_ptr())) })
        .unwrap_or_else(|e| format!(r#"{{"ok":false,"error":"{e}"}}"#));

    output_string(&mut env, result)
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_identitySummary(
    mut env: JNIEnv,
    _class: JClass,
    id: jlong,
) -> jstring {
    output_string(
        &mut env,
        take_reply(crate::ffi::aether_identity_summary(id as u64)),
    )
}

#[no_mangle]
#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_scanStart(
    mut env: JNIEnv,
    _class: JClass,
    identity_id: jlong,
    payload: JString,
) -> jstring {
    let result = make_c_string(input_string(&mut env, payload))
        .map(|value| unsafe {
            take_reply(crate::ffi::aether_scan_start(identity_id as u64, value.as_ptr()))
        })
        .unwrap_or_else(|e| format!(r#"{{"ok":false,"error":"{e}"}}"#));
    output_string(&mut env, result)
}

pub extern "system" fn Java_com_aether_app_AetherNative_tunnelStart(
    mut env: JNIEnv,
    _class: JClass,
    identity_id: jlong,
    payload: JString,
) -> jstring {
    let result = make_c_string(input_string(&mut env, payload))
        .map(|value| unsafe {
            take_reply(crate::ffi::aether_tunnel_start(
                identity_id as u64,
                value.as_ptr(),
            ))
        })
        .unwrap_or_else(|e| format!(r#"{{"ok":false,"error":"{e}"}}"#));

    output_string(&mut env, result)
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_jobPoll(
    mut env: JNIEnv,
    _class: JClass,
    id: jlong,
) -> jstring {
    output_string(&mut env, take_reply(crate::ffi::aether_job_poll(id as u64)))
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_jobCancel(
    mut env: JNIEnv,
    _class: JClass,
    id: jlong,
) -> jstring {
    output_string(
        &mut env,
        take_reply(crate::ffi::aether_job_cancel(id as u64)),
    )
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_jobFree(
    mut env: JNIEnv,
    _class: JClass,
    id: jlong,
) -> jstring {
    output_string(&mut env, take_reply(crate::ffi::aether_job_free(id as u64)))
}

#[no_mangle]
pub extern "system" fn Java_com_aether_app_AetherNative_identityFree(
    mut env: JNIEnv,
    _class: JClass,
    id: jlong,
) -> jstring {
    output_string(
        &mut env,
        take_reply(crate::ffi::aether_identity_free(id as u64)),
    )
}
