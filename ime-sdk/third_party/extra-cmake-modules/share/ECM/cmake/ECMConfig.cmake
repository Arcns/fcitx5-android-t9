get_filename_component(_ecm_prefix "${CMAKE_CURRENT_LIST_DIR}/../../.." ABSOLUTE)

set(ECM_FIND_MODULE_DIR "${_ecm_prefix}/find-modules")
set(ECM_MODULE_DIR "${_ecm_prefix}/modules")
set(ECM_KDE_MODULE_DIR "${_ecm_prefix}/kde-modules")
set(ECM_PREFIX "${_ecm_prefix}")
set(ECM_MODULE_PATH "${ECM_MODULE_DIR}" "${ECM_FIND_MODULE_DIR}" "${ECM_KDE_MODULE_DIR}")
set(ECM_GLOBAL_FIND_VERSION "${ECM_FIND_VERSION}")

include("${ECM_MODULE_DIR}/ECMUseFindModules.cmake")
