package com.sysnote.utility

import com.sysnote.utility.di.platformModules as managerPlatformModules

class NoteApplication : BaseNoteApplication() {
    override val platformModules = managerPlatformModules
}
