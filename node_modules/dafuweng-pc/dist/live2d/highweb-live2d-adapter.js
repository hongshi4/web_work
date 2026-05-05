(function () {
  window.__HIGHWEB_LIVE2D_LAST_ERROR = ''

  function setLastError(error) {
    window.__HIGHWEB_LIVE2D_LAST_ERROR = (error && error.message) ? error.message : String(error)
  }

  function loadScript(src) {
    return new Promise(function (resolve, reject) {
      var existing = document.querySelector('script[data-live2d-vendor="' + src + '"]')
      if (existing) {
        if (existing.dataset.loaded === 'true') {
          resolve()
          return
        }
        existing.addEventListener('load', function () { resolve() }, { once: true })
        existing.addEventListener('error', function () { reject(new Error('load failed: ' + src)) }, { once: true })
        return
      }

      var script = document.createElement('script')
      script.src = src
      script.async = true
      script.dataset.live2dVendor = src
      script.addEventListener('load', function () {
        script.dataset.loaded = 'true'
        resolve()
      }, { once: true })
      script.addEventListener('error', function () {
        reject(new Error('load failed: ' + src))
      }, { once: true })
      document.body.appendChild(script)
    })
  }

  function fitModel(model, canvas) {
    var w = canvas.clientWidth || canvas.width || 460
    var h = canvas.clientHeight || canvas.height || 620
    var internalModel = model.internalModel || {}
    var naturalWidth = internalModel.width || internalModel.originalWidth || model.width || 1
    var naturalHeight = internalModel.height || internalModel.originalHeight || model.height || 1
    var width = Math.max(naturalWidth, 1)
    var height = Math.max(naturalHeight, 1)
    var scaleX = (w * 0.92) / width
    var scaleY = (h * 1.65) / height
    var scale = Math.max(scaleX, scaleY)

    if (model.scale && typeof model.scale.set === 'function') {
      model.scale.set(scale)
    }
    if (model.anchor && typeof model.anchor.set === 'function') {
      model.anchor.set(0.5, 0)
    } else if (model.pivot && typeof model.pivot.set === 'function') {
      model.pivot.set(width / 2, 0)
    }

    model.x = w * 0.5
    model.y = h * 0.04
    model.__highwebBaseX = model.x
    model.__highwebBaseY = model.y
    model.__highwebBaseRotation = 0
  }

  function getCoreModel(model) {
    return model && model.internalModel && model.internalModel.coreModel
  }

  function getInternalModel(model) {
    return model && model.internalModel
  }

  function extractLipSyncIds(modelSettings) {
    if (!modelSettings || !modelSettings.Groups || !modelSettings.Groups.length) {
      return []
    }

    for (var i = 0; i < modelSettings.Groups.length; i += 1) {
      var group = modelSettings.Groups[i]
      if (group && group.Name === 'LipSync' && Array.isArray(group.Ids)) {
        return group.Ids.slice()
      }
    }
    return []
  }

  function setFirstAvailableParameter(coreModel, ids, value) {
    if (!coreModel || !ids || !ids.length) {
      return
    }

    for (var i = 0; i < ids.length; i += 1) {
      try {
        var id = ids[i]
        var index = typeof coreModel.getParameterIndex === 'function' ? coreModel.getParameterIndex(id) : -1
        if (typeof index === 'number' && index >= 0) {
          if (typeof coreModel.setParameterValueById === 'function') {
            coreModel.setParameterValueById(id, value)
            return
          }
          if (typeof coreModel.setParameterValueByIndex === 'function') {
            coreModel.setParameterValueByIndex(index, value)
            return
          }
          if (coreModel.parameters && coreModel.parameters.values) {
            coreModel.parameters.values[index] = value
            return
          }
        }
        if (typeof coreModel.setParameterValueById === 'function') {
          coreModel.setParameterValueById(id, value)
          return
        }
      } catch (error) {}
    }
  }

  function addFirstAvailableParameter(coreModel, ids, value) {
    if (!coreModel || !ids || !ids.length) {
      return
    }

    for (var i = 0; i < ids.length; i += 1) {
      try {
        var id = ids[i]
        var index = typeof coreModel.getParameterIndex === 'function' ? coreModel.getParameterIndex(id) : -1
        if (typeof index === 'number' && index >= 0) {
          if (typeof coreModel.addParameterValueById === 'function') {
            coreModel.addParameterValueById(id, value)
            return
          }
          if (typeof coreModel.addParameterValueByIndex === 'function') {
            coreModel.addParameterValueByIndex(index, value)
            return
          }
          if (coreModel.parameters && coreModel.parameters.values) {
            coreModel.parameters.values[index] += value
            return
          }
        }
        if (typeof coreModel.addParameterValueById === 'function') {
          coreModel.addParameterValueById(id, value)
          return
        }
      } catch (error) {}
    }
  }

  function applyParameters(model, speaking, elapsedMs) {
    var coreModel = getCoreModel(model)
    if (!coreModel) {
      return
    }

    try {
      setFirstAvailableParameter(coreModel, ['ParamEyeLSmile', 'PARAM_EYE_L_SMILE'], 0)
      setFirstAvailableParameter(coreModel, ['ParamEyeRSmile', 'PARAM_EYE_R_SMILE'], 0)
      setFirstAvailableParameter(coreModel, ['ParamCheek', 'PARAM_CHEEK'], 0)
      setFirstAvailableParameter(coreModel, ['ParamMouthUp', 'PARAM_MOUTH_UP'], 0)
      setFirstAvailableParameter(coreModel, ['ParamMouthForm', 'PARAM_MOUTH_FORM'], 0)
      setFirstAvailableParameter(coreModel, ['ParamBrowLY', 'PARAM_BROW_L_Y'], 0)
      setFirstAvailableParameter(coreModel, ['ParamBrowRY', 'PARAM_BROW_R_Y'], 0)
      setFirstAvailableParameter(coreModel, ['ParamAngleX', 'PARAM_ANGLE_X'], 0)
      setFirstAvailableParameter(coreModel, ['ParamAngleY', 'PARAM_ANGLE_Y'], 0)
      setFirstAvailableParameter(coreModel, ['ParamAngleZ', 'PARAM_ANGLE_Z'], 0)
      setFirstAvailableParameter(coreModel, ['ParamBodyAngleX', 'PARAM_BODY_ANGLE_X'], 0)
      setFirstAvailableParameter(coreModel, ['ParamEyeBallX', 'PARAM_EYE_BALL_X'], 0)
      setFirstAvailableParameter(coreModel, ['ParamEyeBallY', 'PARAM_EYE_BALL_Y'], 0)
      setFirstAvailableParameter(coreModel, ['ParamBrowLAngle', 'PARAM_BROW_L_ANGLE'], 0)
      setFirstAvailableParameter(coreModel, ['ParamBrowRAngle', 'PARAM_BROW_R_ANGLE'], 0)
    } catch (error) {
      setLastError(error)
    }
  }

  var SPEAKING_MOUTH_MIN = 0.48
  var SPEAKING_MOUTH_MAX = 0.92
  var SPEAKING_MOUTH_FREQUENCY = 3

  function getSpeakingMouthValue(elapsedMs) {
    var elapsed = Math.max(0, elapsedMs || 0) / 1000
    var wave = (Math.sin(elapsed * Math.PI * 2 * SPEAKING_MOUTH_FREQUENCY) + 1) / 2
    var roundedWave = Math.pow(wave, 0.6)
    return SPEAKING_MOUTH_MIN + roundedWave * (SPEAKING_MOUTH_MAX - SPEAKING_MOUTH_MIN)
  }

  function getMouthValue(speaking, elapsedMs) {
    var externalLevel = arguments.length > 2 ? arguments[2] : null
    if (speaking) {
      if (typeof externalLevel === 'number' && !isNaN(externalLevel)) {
        return Math.max(SPEAKING_MOUTH_MIN, Math.min(SPEAKING_MOUTH_MAX, externalLevel))
      }
      return getSpeakingMouthValue(elapsedMs)
    }
    if (typeof externalLevel === 'number' && !isNaN(externalLevel)) {
      return Math.max(0, Math.min(1, externalLevel))
    }
    return 0
  }

  function applyLipSync(model, speaking, elapsedMs, externalLevel, lipSyncIds) {
    var coreModel = getCoreModel(model)
    if (!coreModel) {
      return
    }

    var mouth = getMouthValue(speaking, elapsedMs, externalLevel)
    try {
      if (lipSyncIds && lipSyncIds.length) {
        for (var i = 0; i < lipSyncIds.length; i += 1) {
          setFirstAvailableParameter(coreModel, [lipSyncIds[i]], mouth)
        }
      } else {
        setFirstAvailableParameter(coreModel, ['PARAM_MOUTH_OPEN_Y', 'ParamMouthOpenY'], mouth)
      }
      setFirstAvailableParameter(coreModel, ['PARAM_A', 'ParamA'], mouth * 0.85)
    } catch (error) {
      setLastError(error)
    }
  }

  function patchInternalUpdate(model, state) {
    var internalModel = getInternalModel(model)
    if (!internalModel || typeof internalModel.update !== 'function' || state.__updatePatched) {
      return
    }

    var originalUpdate = internalModel.update.bind(internalModel)
    internalModel.update = function () {
      var result = originalUpdate.apply(internalModel, arguments)
      applyLipSync(model, state.isSpeaking(), state.getElapsed(), state.getLipSyncLevel(), state.getLipSyncIds())
      return result
    }
    state.__restoreUpdate = function () {
      internalModel.update = originalUpdate
    }
    state.__updatePatched = true
  }

  function patchModelUpdate(model, state) {
    if (!model || typeof model.update !== 'function' || state.__modelUpdatePatched) {
      return
    }

    var originalUpdate = model.update.bind(model)
    model.update = function () {
      var result = originalUpdate.apply(model, arguments)
      applyParameters(model, state.isSpeaking(), state.getElapsed())
      applyStageMotion(model)
      applyLipSync(model, state.isSpeaking(), state.getElapsed(), state.getLipSyncLevel(), state.getLipSyncIds())
      return result
    }
    state.__restoreModelUpdate = function () {
      model.update = originalUpdate
    }
    state.__modelUpdatePatched = true
  }

  function attachLipSyncHook(model, state) {
    var internalModel = getInternalModel(model)
    if (!internalModel || state.__lipSyncHooked) {
      return
    }

    var apply = function () {
      applyLipSync(model, state.isSpeaking(), state.getElapsed(), state.getLipSyncLevel(), state.getLipSyncIds())
    }

    patchModelUpdate(model, state)

    if (typeof internalModel.on === 'function') {
      internalModel.on('afterModelUpdate', apply)
      state.__disposeLipSync = function () {
        if (typeof internalModel.off === 'function') {
          internalModel.off('afterModelUpdate', apply)
        } else if (typeof internalModel.removeListener === 'function') {
          internalModel.removeListener('afterModelUpdate', apply)
        }
      }
      state.__lipSyncHooked = true
      return
    }

    patchInternalUpdate(model, state)
    if (state.__updatePatched) {
      state.__lipSyncHooked = true
      return
    }

    state.__fallbackLipSync = apply
    state.__lipSyncHooked = true
  }

  function applyStageMotion(model) {
    model.x = typeof model.__highwebBaseX === 'number' ? model.__highwebBaseX : model.x
    model.y = typeof model.__highwebBaseY === 'number' ? model.__highwebBaseY : model.y
    model.rotation = 0
  }

  async function createInstance(options) {
    try {
      await loadScript('/live2d/vendor/pixi.min.js')
      await loadScript('/live2d/vendor/live2d.min.js')
      await loadScript('/live2d/vendor/live2dcubismcore.min.js')
      await loadScript('/live2d/vendor/index.min.js')

      if (!window.PIXI || !window.PIXI.live2d || !window.PIXI.live2d.Live2DModel) {
        throw new Error('PIXI live2d runtime not ready')
      }

      var canvas = options.canvas
      var modelPath = options.model
      var modelSettings = null
      try {
        var settingsResp = await fetch(modelPath, { cache: 'no-store' })
        if (settingsResp.ok) {
          modelSettings = await settingsResp.json()
        }
      } catch (error) {}
      var app = new window.PIXI.Application({
        view: canvas,
        autoStart: true,
        transparent: true,
        antialias: true,
        resizeTo: canvas.parentElement
      })

      var model = await window.PIXI.live2d.Live2DModel.from(modelPath, {
        autoInteract: false,
        motionPreload: 'NONE'
      })

      app.stage.addChild(model)
      fitModel(model, canvas)
      try {
        if (model.internalModel && model.internalModel.motionManager && typeof model.internalModel.motionManager.stopAllMotions === 'function') {
          model.internalModel.motionManager.stopAllMotions()
        }
      } catch (error) {
        setLastError(error)
      }

      function onResize() {
        try {
          fitModel(model, canvas)
        } catch (error) {
          setLastError(error)
        }
      }

      window.addEventListener('resize', onResize)

      var speaking = false
      var elapsedMs = 0
      var runtimeState = {
        __lipSyncHooked: false,
        __disposeLipSync: null,
        __fallbackLipSync: null,
        __restoreUpdate: null,
        __restoreModelUpdate: null,
        __updatePatched: false,
        __modelUpdatePatched: false,
        lipSyncLevel: null,
        lipSyncIds: extractLipSyncIds(modelSettings),
        isSpeaking: function () {
          return speaking
        },
        getElapsed: function () {
          return elapsedMs
        },
        getLipSyncLevel: function () {
          return runtimeState.lipSyncLevel
        },
        getLipSyncIds: function () {
          return runtimeState.lipSyncIds || []
        }
      }

      attachLipSyncHook(model, runtimeState)

      var afterModelPriority = window.PIXI.UPDATE_PRIORITY ? window.PIXI.UPDATE_PRIORITY.LOW : -25
      app.ticker.add(function () {
        var delta = app.ticker.deltaMS || 16
        elapsedMs += delta
        applyParameters(model, speaking, elapsedMs)
        applyStageMotion(model)
        applyLipSync(model, speaking, elapsedMs, runtimeState.lipSyncLevel, runtimeState.lipSyncIds)
        if (typeof runtimeState.__fallbackLipSync === 'function') {
          runtimeState.__fallbackLipSync()
        }
      }, null, afterModelPriority)

      applyParameters(model, speaking, elapsedMs)
      return {
        speak: function () {
          speaking = true
          applyParameters(model, speaking, elapsedMs)
          applyLipSync(model, speaking, elapsedMs, runtimeState.lipSyncLevel, runtimeState.lipSyncIds)
        },
        stop: function () {
          speaking = false
          runtimeState.lipSyncLevel = 0
          applyLipSync(model, false, elapsedMs, runtimeState.lipSyncLevel, runtimeState.lipSyncIds)
          try {
            if (model.internalModel && model.internalModel.motionManager && typeof model.internalModel.motionManager.stopAllMotions === 'function') {
              model.internalModel.motionManager.stopAllMotions()
            }
          } catch (error) {
            setLastError(error)
          }
        },
        setText: function () {},
        setLipSyncLevel: function (level) {
          runtimeState.lipSyncLevel = typeof level === 'number' && !isNaN(level) ? level : null
          applyLipSync(model, speaking, elapsedMs, runtimeState.lipSyncLevel, runtimeState.lipSyncIds)
        },
        destroy: function () {
          window.removeEventListener('resize', onResize)
          if (typeof runtimeState.__disposeLipSync === 'function') {
            runtimeState.__disposeLipSync()
          }
          if (typeof runtimeState.__restoreUpdate === 'function') {
            runtimeState.__restoreUpdate()
          }
          if (typeof runtimeState.__restoreModelUpdate === 'function') {
            runtimeState.__restoreModelUpdate()
          }
          try {
            model.destroy()
          } catch (error) {}
          try {
            app.destroy(true, { children: true, texture: false, baseTexture: false })
          } catch (error) {}
        }
      }
    } catch (error) {
      setLastError(error)
      throw error
    }
  }

  window.HighwebLive2D = {
    create: createInstance,
    getLastError: function () {
      return window.__HIGHWEB_LIVE2D_LAST_ERROR || ''
    }
  }
})()
